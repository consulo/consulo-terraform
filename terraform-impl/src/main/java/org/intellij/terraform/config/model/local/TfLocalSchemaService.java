// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.local;

import com.google.gson.JsonObject;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.application.ReadAction;
import consulo.application.progress.ProgressIndicator;
import consulo.application.progress.Task;
import consulo.application.util.concurrent.AppExecutorUtil;
import consulo.application.util.registry.Registry;
import consulo.component.ProcessCanceledException;
import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.component.persist.StoragePathMacros;
import consulo.disposer.Disposable;
import consulo.fileEditor.FileEditorManager;
import consulo.language.editor.DaemonCodeAnalyzer;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.logging.Logger;
import consulo.logging.attachment.AttachmentFactory;
import consulo.logging.attachment.RuntimeExceptionWithAttachments;
import consulo.process.util.CapturingProcessAdapter;
import consulo.project.Project;
import consulo.project.ProjectManager;
import consulo.project.util.ProjectUtil;
import consulo.terraform.localize.HCLLocalize;
import consulo.util.lang.StringUtil;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.fileType.FileType;
import consulo.virtualFileSystem.fileType.FileTypeRegistry;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.config.model.ModuleDetectionUtilKt;
import org.intellij.terraform.config.model.ProviderTier;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.config.model.loader.LoadersKt;
import org.intellij.terraform.config.model.loader.TfMetadataLoader;
import org.intellij.terraform.config.util.TfExecutor;
import org.intellij.terraform.config.util.TfExecutorUtilKt;
import org.intellij.terraform.hcl.HclFileType;
import org.intellij.terraform.install.TfToolType;
import org.intellij.terraform.opentofu.OpenTofuFileType;
import org.jspecify.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

/**
 * Builds provider models from the lock file of a module by running `terraform providers schema -json` with the local CLI.
 * <p>
 * The information about generated model json files (the lock file and its timestamp) is kept in the project workspace file
 * (see {@link TfLocalMetaEntity}).
 */
@State(name = "TfLocalSchemaService", storages = @Storage(StoragePathMacros.WORKSPACE_FILE))
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public class TfLocalSchemaService implements PersistentStateComponent<TfLocalSchemaService.MetaState>, Disposable {
  private static final Logger LOG = Logger.getInstance(TfLocalSchemaService.class);

  public static class MetaState {
    public List<TfLocalMetaEntity> entities = new ArrayList<>();
  }

  private final Project project;

  // replacement of the workspace model entities storage
  private final List<TfLocalMetaEntity> metaEntities = new ArrayList<>();

  private final Map<String, ModelComputation> modelComputationCache = new ConcurrentHashMap<>();

  private final Semaphore buildPermits;

  private final DebouncedRunner daemonRestarter;

  private final DebouncedRunner orphanCollector;

  private volatile boolean disposed;

  @Inject
  public TfLocalSchemaService(Project project) {
    this.project = project;
    int parallelism = Registry.intValue("terraform.registry.metadata.parallelism", 4);
    this.buildPermits = new Semaphore(Math.max(1, parallelism));
    this.daemonRestarter = new DebouncedRunner(TfLocalSchemaServiceKt.DAEMON_RESTART_DEBOUNCE_TIMEOUT, this::restartDaemon);
    this.orphanCollector = new DebouncedRunner(TfLocalSchemaServiceKt.ORPHAN_COLLECTOR_DEBOUNCE_TIMEOUT, this::collectOrphans);
  }

  public Project getProject() {
    return project;
  }

  @Override
  public MetaState getState() {
    MetaState state = new MetaState();
    synchronized (metaEntities) {
      state.entities = new ArrayList<>(metaEntities);
    }
    return state;
  }

  @Override
  public void loadState(MetaState state) {
    synchronized (metaEntities) {
      metaEntities.clear();
      metaEntities.addAll(state.entities);
    }
  }

  @Override
  public void dispose() {
    disposed = true;
    daemonRestarter.cancel();
    orphanCollector.cancel();
    for (ModelComputation computation : modelComputationCache.values()) {
      computation.cancel();
    }
    modelComputationCache.clear();
  }

  public @Nullable TfTypeModel getModel(VirtualFile virtualFile) {
    VirtualFile lock = findLockFile(virtualFile);
    if (lock == null) return null;
    ModelComputation myDeferred = modelComputationCache.get(lock.getUrl());

    if (myDeferred == null || myDeferred.future.isCancelled()) {
      if (TfLocalSchemaServiceKt.getBuildLocalMetadataAutomatically()) {
        scheduleModelRebuild(Set.of(lock)).getValueAsync();
      }
      return null;
    }

    if (!myDeferred.future.isDone()) {
      myDeferred.start();
      return null;
    }

    try {
      return myDeferred.future.join();
    }
    catch (Exception e) {
      LOG.warn("Failed to load local model for " + lock, e);
      return null;
    }
  }

  /**
   * Blocking: should be called from a background thread.
   */
  public void clearLocalModel(VirtualFile virtualFile) {
    VirtualFile lock = findLockFile(virtualFile);
    if (lock == null) return;
    ModelComputation removed = modelComputationCache.remove(lock.getUrl());
    if (removed != null) removed.cancel();

    synchronized (metaEntities) {
      metaEntities.removeIf(it -> it.getLockFile().equals(lock.getUrl()));
    }
  }

  public @Nullable VirtualFile findLockFile(VirtualFile file) {
    if (TfLocalSchemaServiceKt.isTfLock(file)) return file;
    for (VirtualFile parent : ModuleDetectionUtilKt.getVFSParents(file, project)) {
      if (!parent.isDirectory()) continue;
      VirtualFile child = parent.findChild(TfLocalSchemaServiceKt.TERRAFORM_LOCK_FILE_NAME);
      if (child != null) return child;
    }
    return null;
  }

  @RequiredReadAction
  public @Nullable PsiFile getLockFilePsi(@Nullable VirtualFile file) {
    if (!TfLocalSchemaServiceKt.isTfLock(file) || file == null || !file.isValid()) return null;
    PsiFile psiFile = PsiManager.getInstance(project).findFile(file);
    return psiFile != null && psiFile.isValid() ? psiFile : null;
  }

  private void restartDaemon() {
    awaitModelsReady();
    ReadAction.run(() -> {
      Set<PsiFile> openTerraformFiles = getOpenTerraformFiles();
      LOG.info("openTerraformFiles to restart: " + openTerraformFiles);
      for (PsiFile openTerraformFile : openTerraformFiles) {
        DaemonCodeAnalyzer.getInstance(openTerraformFile.getProject()).restart(openTerraformFile);
      }
    });
  }

  private static Set<PsiFile> getOpenTerraformFiles() {
    FileTypeRegistry fileTypeManager = FileTypeRegistry.getInstance();
    List<FileType> fileTypes = List.of(TerraformFileType.INSTANCE, OpenTofuFileType.INSTANCE, HclFileType.INSTANCE);
    Set<PsiFile> result = new LinkedHashSet<>();
    for (Project project : ProjectManager.getInstance().getOpenProjects()) {
      if (project.isDisposed()) continue;
      for (VirtualFile virtualFile : FileEditorManager.getInstance(project).getOpenFiles()) {
        if (fileTypes.stream().noneMatch(it -> fileTypeManager.isFileOfType(virtualFile, it))) continue;
        PsiFile psiFile = PsiManager.getInstance(project).findFile(virtualFile);
        if (psiFile != null) result.add(psiFile);
      }
    }
    return result;
  }

  public ScheduledModels scheduleModelRebuild(Set<VirtualFile> virtualFiles) {
    return scheduleModelRebuild(virtualFiles, false);
  }

  public ScheduledModels scheduleModelRebuild(Set<VirtualFile> virtualFiles, boolean explicitlyAllowRunningProcess) {
    if (disposed) return new ScheduledModels(List.of());

    List<ModelComputation> scheduled = new ArrayList<>();
    Set<VirtualFile> locks = new LinkedHashSet<>();
    for (VirtualFile file : virtualFiles) {
      VirtualFile lock = findLockFile(file);
      if (lock != null) locks.add(lock);
    }
    for (VirtualFile lock : locks) {
      ModelComputation previous = modelComputationCache.get(lock.getUrl());
      if (previous != null) previous.cancel();
      if (lock.exists()) {
        ModelComputation computation = buildModel(lock, explicitlyAllowRunningProcess);
        modelComputationCache.put(lock.getUrl(), computation);
        scheduled.add(computation);
      }
      else {
        modelComputationCache.remove(lock.getUrl());
      }
    }
    if (!locks.isEmpty()) {
      daemonRestarter.cancelPreviousAndRun();
    }
    return new ScheduledModels(scheduled);
  }

  /**
   * Blocking: waits for all started model computations. Should be called from a background thread.
   */
  public void awaitModelsReady() {
    for (ModelComputation computation : new ArrayList<>(modelComputationCache.values())) {
      if (!computation.started.get()) continue;
      try {
        computation.future.get();
      }
      catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        return;
      }
      catch (CancellationException | ExecutionException ignored) {
      }
    }
  }

  private @Nullable String buildProviderMeta(Collection<ProviderInfo> providers) {
    JsonObject metadataNode = new JsonObject();
    for (ProviderInfo providerInfo : providers) {
      JsonObject info = new JsonObject();
      info.addProperty("type", "providers");
      JsonObject attributes = new JsonObject();
      attributes.addProperty("name", providerInfo.getName());
      attributes.addProperty("namespace", providerInfo.getNamespace());
      attributes.addProperty("full-name", providerInfo.getFullName());
      attributes.addProperty("tier", ProviderTier.TIER_LOCAL.getLabel());
      attributes.addProperty(Constants.HCL_VERSION_IDENTIFIER, providerInfo.getVersion());
      info.add("attributes", attributes);
      metadataNode.add(providerInfo.getFullName().toLowerCase(Locale.ROOT), info);
    }
    return LoadersKt.tfJsonMapper.toJson(metadataNode);
  }

  private ModelComputation buildModel(VirtualFile lock, boolean explicitlyAllowRunningProcess) {
    ModelComputation computation = new ModelComputation(lock, explicitlyAllowRunningProcess);
    if (TfLocalSchemaServiceKt.getBuildLocalMetadataEagerly() || explicitlyAllowRunningProcess) {
      computation.start();
    }
    return computation;
  }

  private String retrieveJsonForTfLock(VirtualFile lock, boolean explicitlyAllowRunningProcess) throws Exception {
    TfLocalMetaEntity lockData;
    int count;
    synchronized (metaEntities) {
      lockData = metaEntities.stream().filter(it -> it.getLockFile().equals(lock.getUrl())).findFirst().orElse(null);
      count = metaEntities.size();
    }
    LOG.info("building local model lockData: " + (lockData != null ? lock.getName() : null) + " among " + count);

    if (lockData != null && lockData.timeStamp() >= lock.getTimeStamp()) {
      try {
        return readLockDataJsonFile(lockData.getJsonPath());
      }
      catch (ProcessCanceledException e) {
        throw e;
      }
      catch (Exception e) {
        LOG.warn("Cannot load model json: " + lock, e);
      }
    }

    String generated = null;
    Exception generateException = null;
    try {
      generated = generateNewJsonFile(lock, explicitlyAllowRunningProcess);
    }
    catch (ProcessCanceledException e) {
      throw e;
    }
    catch (Exception e) {
      generateException = e;
      LOG.info("failed to generate new model for lock: " + lock.getName(), e);
    }

    String jsonFilePath;
    if (generated != null) {
      jsonFilePath = generated;
    }
    else if (lockData != null) {
      try {
        readLockDataJsonFile(lockData.getJsonPath());
        LOG.info("using previous logData for: " + lock.getName());
        jsonFilePath = lockData.getJsonPath();
      }
      catch (Exception lockDataException) {
        LOG.info("failed to load previous lock data: " + lock.getName(), lockDataException);
        if (generateException != null) {
          generateException.addSuppressed(lockDataException);
          throw generateException;
        }
        else {
          throw lockDataException;
        }
      }
    }
    else {
      throw Objects.requireNonNull(generateException);
    }

    updateWorkspaceModel(lock, lockData, jsonFilePath);

    return readLockDataJsonFile(jsonFilePath);
  }

  private String readLockDataJsonFile(String path) throws IOException {
    return Files.readString(getLocalModelPath().resolve(path));
  }

  private static String addLockFileDataString(@Nullable String lockFileData, String localModelJson) {
    return "{ \"metadata\": " + (lockFileData != null ? lockFileData : "{}") + ", \"schemas\": " + localModelJson + " }";
  }

  public Path getLocalModelPath() {
    Path localModelsPath = ProjectUtil.getProjectCachePath(project, "terraform-local-models");
    try {
      Files.createDirectories(localModelsPath);
    }
    catch (IOException e) {
      throw new RuntimeException(e);
    }
    return localModelsPath;
  }

  private String generateNewJsonFile(VirtualFile lock, boolean explicitlyAllowRunningProcess) throws Exception {
    if (!explicitlyAllowRunningProcess && !TfLocalSchemaServiceKt.getBuildLocalMetadataAutomatically()) {
      throw new IllegalStateException("generateNewJsonFile is not enabled");
    }
    String jsonFromProcess = buildJsonFromTerraformProcess(project, lock);
    Collection<ProviderInfo> lockFileProviders = ReadAction.compute(() -> {
      PsiFile lockFilePsi = getLockFilePsi(lock);
      return lockFilePsi != null ? LockFileParserKt.collectProviders(lockFilePsi).values() : null;
    });
    String lockFileDataString = lockFileProviders != null ? buildProviderMeta(lockFileProviders) : null;
    String modelJson = addLockFileDataString(lockFileDataString, jsonFromProcess);
    String uuid = UUID.randomUUID().toString();
    Path localModelPath = getLocalModelPath();
    Path jsonFile = localModelPath.resolve(uuid + ".json");
    Files.writeString(jsonFile, modelJson);
    orphanCollector.cancelPreviousAndRun();
    return localModelPath.relativize(jsonFile).toString();
  }

  private void collectOrphans() {
    awaitModelsReady();
    Path localModelPath = getLocalModelPath();
    List<Path> allModelFiles;
    try (Stream<Path> paths = Files.list(localModelPath)) {
      allModelFiles = paths.map(localModelPath::relativize).toList();
    }
    catch (IOException e) {
      LOG.warn("Cannot list " + localModelPath, e);
      return;
    }

    Set<String> usedMeta = new HashSet<>();
    synchronized (metaEntities) {
      for (TfLocalMetaEntity entity : metaEntities) {
        usedMeta.add(entity.getJsonPath());
      }
    }

    LOG.info("OrphanMetadataCollection: " + localModelPath + " allModelFiles = " + allModelFiles + ", usedMeta = " + usedMeta);

    for (Path file : allModelFiles) {
      if (!usedMeta.contains(file.toString())) {
        try {
          Files.deleteIfExists(localModelPath.resolve(file));
        }
        catch (IOException e) {
          LOG.warn("Cannot delete " + file, e);
        }
      }
    }
  }

  private void updateWorkspaceModel(VirtualFile lock, @Nullable TfLocalMetaEntity prevLockData, String newJson) {
    long timeStamp = lock.getTimeStamp();
    int low = (int)(timeStamp & 0xFFFFFFFFL);
    int high = (int)(timeStamp >> 32);
    synchronized (metaEntities) {
      if (prevLockData != null) metaEntities.remove(prevLockData);
      metaEntities.add(new TfLocalMetaEntity(low, high, newJson, lock.getUrl()));
    }
  }

  private TfTypeModel buildModelFromJson(String json) {
    TfMetadataLoader loader = new TfMetadataLoader();
    try (InputStream input = new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8))) {
      loader.loadOne("local-schema.json", input);
    }
    catch (IOException e) {
      throw new RuntimeException(e);
    }
    loader.loadFrom(TypeModelProvider.getGlobalModel());
    return loader.buildModel();
  }

  private String buildJsonFromTerraformProcess(Project project, VirtualFile lock) {
    LOG.info("building local model buildJsonFromTerraformProcess: " + lock);
    CapturingProcessAdapter capturingProcessAdapter = new CapturingProcessAdapter();

    TfToolType toolType = TfExecutorUtilKt.getApplicableToolType(lock);
    VirtualFile workDirectory = Objects.requireNonNull(lock.getParent());
    boolean success = TfExecutor.in(project, toolType)
      .withPresentableName(HCLLocalize.rebuildingLocalSchema().get())
      .withParameters("providers", "schema", "-json")
      .withWorkDirectory(workDirectory.getPath())
      .withPassParentEnvironment(true)
      //.showOutputOnError()
      .withProcessListener(capturingProcessAdapter)
      .execute();

    LOG.info("building local model buildJsonFromTerraformProcess result: " + success + "  " + lock);

    String stdout = capturingProcessAdapter.getOutput().getStdout();
    if (!success || stdout.isEmpty()) {
      String truncatedOutput = StringUtil.shortenTextWithEllipsis(stdout, 1024, 256);
      String stderr = capturingProcessAdapter.getOutput().getStderr();
      LOG.warn("failed to build model for " + lock + ": \n" + truncatedOutput + "\n" + stderr);

      throw new RuntimeExceptionWithAttachments(
        HCLLocalize.dialogMessageFailedToGetOutputTerraformProvidersCommandFor(lock,
                                                                                 capturingProcessAdapter.getOutput().getExitCode(),
                                                                                 toolType.getExecutableName()).get(),
        AttachmentFactory.get().create("truncatedOutput.txt", truncatedOutput),
        AttachmentFactory.get().create("stderror.txt", stderr)
      );
    }

    return stdout;
  }

  /**
   * Result of {@link #scheduleModelRebuild}: the computations are started (if lazy) when the value is requested.
   */
  public static final class ScheduledModels {
    private final List<ModelComputation> computations;

    private ScheduledModels(List<ModelComputation> computations) {
      this.computations = computations;
    }

    /**
     * Starts the scheduled computations and returns a future with all the models.
     */
    public CompletableFuture<List<TfTypeModel>> getValueAsync() {
      List<CompletableFuture<TfTypeModel>> futures = new ArrayList<>();
      for (ModelComputation computation : computations) {
        computation.start();
        futures.add(computation.future);
      }
      return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
        .thenApply(ignored -> futures.stream().map(CompletableFuture::join).toList());
    }

    /**
     * Blocking: starts the scheduled computations and waits for all the models. Should be called from a background thread.
     */
    public List<TfTypeModel> getValue() {
      try {
        return getValueAsync().join();
      }
      catch (CompletionException e) {
        Throwable cause = e.getCause();
        if (cause instanceof RuntimeException runtimeException) throw runtimeException;
        if (cause instanceof Error error) throw error;
        throw e;
      }
    }
  }

  /**
   * Lazily started model build of a single lock file (replacement of a lazy {@code Deferred}).
   */
  private final class ModelComputation {
    private final VirtualFile lock;
    private final boolean explicitlyAllowRunningProcess;
    final CompletableFuture<TfTypeModel> future = new CompletableFuture<>();
    final AtomicBoolean started = new AtomicBoolean();
    private volatile @Nullable ProgressIndicator indicator;

    ModelComputation(VirtualFile lock, boolean explicitlyAllowRunningProcess) {
      this.lock = lock;
      this.explicitlyAllowRunningProcess = explicitlyAllowRunningProcess;
    }

    void start() {
      if (!started.compareAndSet(false, true)) return;
      if (future.isDone()) return;
      new Task.Backgroundable(project, HCLLocalize.rebuildingLocalSchema(), true) {
        @Override
        public void run(ProgressIndicator progressIndicator) {
          indicator = progressIndicator;
          compute(progressIndicator);
        }
      }.queue();
    }

    private void compute(ProgressIndicator progressIndicator) {
      try {
        while (!buildPermits.tryAcquire(100, TimeUnit.MILLISECONDS)) {
          if (future.isDone()) return;
          progressIndicator.checkCanceled();
        }
      }
      catch (InterruptedException e) {
        future.cancel(false);
        return;
      }
      catch (ProcessCanceledException e) {
        future.cancel(false);
        return;
      }
      try {
        if (future.isDone() || disposed) {
          future.cancel(false);
          return;
        }
        LOG.info("building local model: " + lock);
        TfTypeModel model = buildModelFromJson(retrieveJsonForTfLock(lock, explicitlyAllowRunningProcess));
        future.complete(model);
      }
      catch (ProcessCanceledException e) {
        future.cancel(false);
      }
      catch (Throwable e) {
        future.completeExceptionally(e);
      }
      finally {
        buildPermits.release();
      }
    }

    void cancel() {
      future.cancel(false);
      ProgressIndicator progressIndicator = indicator;
      if (progressIndicator != null) progressIndicator.cancel();
    }
  }

  /**
   * Runs the action after the debounce timeout, cancelling a previously scheduled (or still running) invocation
   * (replacement of {@code LatestInvocationRunner} with a {@code delay}).
   */
  private final class DebouncedRunner {
    private final long delayMs;
    private final Runnable action;
    private @Nullable ScheduledFuture<?> current;

    DebouncedRunner(long delayMs, Runnable action) {
      this.delayMs = delayMs;
      this.action = action;
    }

    synchronized void cancelPreviousAndRun() {
      if (disposed) return;
      ScheduledFuture<?> previous = current;
      if (previous != null) previous.cancel(true);
      current = AppExecutorUtil.getAppScheduledExecutorService().schedule(() -> {
        if (disposed || project.isDisposed()) return;
        try {
          action.run();
        }
        catch (ProcessCanceledException ignored) {
        }
        catch (Exception e) {
          LOG.warn(e);
        }
      }, delayMs, TimeUnit.MILLISECONDS);
    }

    synchronized void cancel() {
      ScheduledFuture<?> previous = current;
      if (previous != null) previous.cancel(true);
      current = null;
    }
  }
}
