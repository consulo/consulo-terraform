// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import consulo.application.Application;
import consulo.application.util.CachedValueProvider;
import consulo.application.util.CachedValuesManager;
import consulo.component.ProcessCanceledException;
import consulo.document.util.TextRange;
import consulo.language.editor.completion.CompletionUtilCore;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileSystemItem;
import consulo.language.psi.PsiManager;
import consulo.language.psi.PsiReference;
import consulo.language.psi.util.LanguageCachedValueUtil;
import consulo.logging.Logger;
import consulo.module.content.ProjectRootManager;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.util.dataholder.Key;
import consulo.util.dataholder.UserDataHolder;
import consulo.util.io.FileUtil;
import consulo.util.lang.Pair;
import consulo.util.lang.StringUtil;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.VirtualFileManager;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.config.model.local.TfDirectoryExcludeServiceKt;
import org.intellij.terraform.config.model.version.MalformedConstraintException;
import org.intellij.terraform.config.model.version.Version;
import org.intellij.terraform.config.model.version.VersionConstraint;
import org.intellij.terraform.config.util.TfExecutorUtilKt;
import org.intellij.terraform.hcl.HclFileType;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.hil.psi.HCLElementLazyReference;
import org.intellij.terraform.hil.psi.ILPsiFile;
import org.intellij.terraform.hil.psi.ILRecursiveVisitor;
import org.intellij.terraform.hil.psi.ILVariable;
import org.intellij.terraform.install.TfToolType;
import org.intellij.terraform.opentofu.OpenTofuFileType;
import org.jspecify.annotations.Nullable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Objects;

public final class ModuleDetectionUtil {
  private static final Logger LOG = Logger.getInstance(ModuleDetectionUtil.class);

  private ModuleDetectionUtil() {
  }

  public static final class ModulesManifest {
    // {
    //   "Key": "",
    //   "Source": "",
    //   "Dir": "."
    // },
    private static final ModuleManifest Terraform012RootModule = new ModuleManifest("", "", "", ".", "");

    private final VirtualFile context;
    private final List<ModuleManifest> modules;

    public ModulesManifest(VirtualFile context, List<ModuleManifest> modules) {
      this.context = context;
      this.modules = modules;
    }

    public VirtualFile getContext() {
      return context;
    }

    public List<ModuleManifest> getModules() {
      return modules;
    }

    public boolean isTerraform012OrNewer() {
      return modules.contains(Terraform012RootModule);
    }

    @Override
    public boolean equals(@Nullable Object o) {
      if (this == o) return true;
      if (!(o instanceof ModulesManifest that)) return false;
      return context.equals(that.context) && modules.equals(that.modules);
    }

    @Override
    public int hashCode() {
      return Objects.hash(context, modules);
    }

    @Override
    public String toString() {
      return "ModulesManifest(context=" + context + ", modules=" + modules + ")";
    }
  }

  /**
   * source - value of Module's `source` property;
   * dir - path relative to project root, usually starts with '.terraform/modules/';
   * root - path inside `dir` directory
   */
  public static final class ModuleManifest {
    private final String source;
    private final String key;
    private final String version;
    private final String dir;
    private final String root;
    private final String full;

    public ModuleManifest(String source, String key, String version, String dir, String root) {
      this.source = source;
      this.key = key;
      this.version = version;
      this.dir = dir;
      this.root = root;
      this.full = dir + (!root.isEmpty() ? "/" + root : "");
    }

    public String getSource() {
      return source;
    }

    public String getKey() {
      return key;
    }

    public String getVersion() {
      return version;
    }

    public String getDir() {
      return dir;
    }

    public String getRoot() {
      return root;
    }

    public String getFull() {
      return full;
    }

    @Override
    public boolean equals(@Nullable Object o) {
      if (this == o) return true;
      if (!(o instanceof ModuleManifest that)) return false;
      return source.equals(that.source) && key.equals(that.key) && version.equals(that.version) && dir.equals(that.dir) &&
             root.equals(that.root);
    }

    @Override
    public int hashCode() {
      return Objects.hash(source, key, version, dir, root);
    }

    @Override
    public String toString() {
      return "ModuleManifest(source=" + source + ", key=" + key + ", version=" + version + ", dir=" + dir + ", root=" + root + ")";
    }
  }

  public static @Nullable Module getAsModuleBlock(HCLBlock moduleBlock) {
    Result<Module> result = getAsModuleBlockOrError(moduleBlock);
    return result != null ? result.getValue() : null;
  }

  public static Result<Module> getAsModuleBlockOrError(HCLBlock moduleBlock) {
    return LanguageCachedValueUtil.getCachedValue(moduleBlock, new ModuleCachedValueProvider(moduleBlock));
  }

  public static class ModuleCachedValueProvider implements CachedValueProvider<Result<Module>> {
    private final HCLBlock block;

    public ModuleCachedValueProvider(HCLBlock block) {
      this.block = block;
    }

    @Override
    public CachedValueProvider.Result<ModuleDetectionUtil.Result<Module>> compute() {
      return doGetAsModuleBlock(block);
    }
  }

  public abstract static class Result<T> {
    public abstract @Nullable T getValue();

    public abstract @Nullable String getFailureString();

    public static final class Success<T> extends Result<T> {
      private final T value;

      public Success(T value) {
        this.value = value;
      }

      @Override
      public T getValue() {
        return value;
      }

      @Override
      public @Nullable String getFailureString() {
        return null;
      }

      @Override
      public boolean equals(@Nullable Object o) {
        return o instanceof Success<?> that && Objects.equals(value, that.value);
      }

      @Override
      public int hashCode() {
        return Objects.hashCode(value);
      }

      @Override
      public String toString() {
        return "Success(value=" + value + ")";
      }
    }

    public static final class Failure<T> extends Result<T> {
      private final String failureString;

      public Failure(String failureString) {
        this.failureString = failureString;
      }

      @Override
      public @Nullable T getValue() {
        return null;
      }

      @Override
      public String getFailureString() {
        return failureString;
      }

      @Override
      public boolean equals(@Nullable Object o) {
        return o instanceof Failure<?> that && failureString.equals(that.failureString);
      }

      @Override
      public int hashCode() {
        return failureString.hashCode();
      }

      @Override
      public String toString() {
        return "Failure(failureString=" + failureString + ")";
      }
    }
  }

  private static final class ModuleUri {
    private final @Nullable String scheme;
    private final String authority;
    private final String repo;
    private final String path;
    private final String params;

    private ModuleUri(@Nullable String scheme, String authority, String repo, String path, String params) {
      this.scheme = scheme;
      this.authority = authority;
      this.repo = repo;
      this.path = path;
      this.params = params;
    }

    private static String normalizeRepoString(String repo) {
      return StringUtil.trimEnd(StringUtil.trimStart(repo, "/"), ".git");
    }

    boolean couldBeReferencedBy(ModuleUri refUri) {
      if (!authority.equals(refUri.authority)) return false;
      if (!normalizeRepoString(repo).equals(normalizeRepoString(refUri.repo))) return false;
      if (!StringUtil.trimStart(path, "/").equals(StringUtil.trimStart(refUri.path, "/"))) return false;
      Map<String, String> it = parseParams(params, false);
      return it.equals(parseParams(refUri.params, true)) || it.equals(parseParams(refUri.params, false));
    }

    static final Pattern URL_REGEX = Pattern.compile("((?:\\w+::?)+)(?://)?([^/?#]*)([^?#;]*)(.*)");
    static final Pattern REF_REGEX = Pattern.compile("((?:\\w+::?)+)?(?://)?([^:/?#]*):?([^?#;]*)(.*)");

    private static Pair<String, String> splitAtDirPrefix(String repoAndPath) {
      int ind = repoAndPath.indexOf("//");
      if (ind == -1) return Pair.create(repoAndPath, "");
      return Pair.create(repoAndPath.substring(0, ind), repoAndPath.substring(ind + 1));
    }

    private static String group(Matcher matcher, int group) {
      String value = matcher.group(group);
      return value != null ? value : "";
    }

    static @Nullable ModuleUri fromModulesJsonSource(String modulesJsonSource) {
      Matcher matcher = URL_REGEX.matcher(modulesJsonSource);
      if (!matcher.matches()) return null;
      String scheme = group(matcher, 1);
      String authority = group(matcher, 2);
      String repoAndPath = group(matcher, 3);
      String paramsStr = group(matcher, 4);
      Pair<String, String> repoAndDir = splitAtDirPrefix(repoAndPath);
      Pair<String, String> paramsAndDir = splitAtDirPrefix(paramsStr);
      String dir = repoAndDir.second.isEmpty() ? paramsAndDir.second : repoAndDir.second;
      return new ModuleUri(scheme, authority, repoAndDir.first, dir, paramsAndDir.first);
    }

    static @Nullable ModuleUri fromReference(String moduleReference) {
      Matcher matcher = REF_REGEX.matcher(moduleReference);
      if (!matcher.matches()) return null;
      String scheme = group(matcher, 1);
      String authority = group(matcher, 2);
      String repoAndPath = group(matcher, 3);
      String paramsStr = group(matcher, 4);
      Pair<String, String> repoAndDir = splitAtDirPrefix(repoAndPath);
      Pair<String, String> paramsAndDir = splitAtDirPrefix(paramsStr);
      String dir = repoAndDir.second.isEmpty() ? paramsAndDir.second : repoAndDir.second;
      return new ModuleUri(StringUtil.nullize(scheme, false), authority, repoAndDir.first, dir, paramsAndDir.first);
    }

    private static Map<String, String> parseParams(String paramString, boolean encode) {
      if (paramString.isBlank()) return Map.of();
      SortedMap<String, String> result = new TreeMap<>();

      String remaining = paramString.startsWith("?") ? paramString.substring(1) : paramString;
      while (!remaining.isEmpty()) {
        int p = remaining.indexOf("=");
        if (p == -1) break;
        String key = remaining.substring(0, p);
        remaining = remaining.substring(p + 1);

        int p1 = remaining.indexOf("&");
        String value;
        if (p1 == -1) {
          value = remaining;
          remaining = "";
        }
        else {
          value = remaining.substring(0, p1);
          remaining = remaining.substring(p1 + 1);
        }

        result.put(key, encode ? URLEncoder.encode(value, StandardCharsets.UTF_8) : value);
      }

      return result;
    }
  }

  public static boolean sourceMatch(String modulesJsonSource, String moduleReference) {
    if (modulesJsonSource.equals(moduleReference) ||
        StringUtil.trimStart(modulesJsonSource, "/").endsWith(StringUtil.trimStart(moduleReference, "/"))) {
      return true;
    }
    ModuleUri modUri = ModuleUri.fromModulesJsonSource(modulesJsonSource);
    if (modUri == null) return false;
    ModuleUri refUri = ModuleUri.fromReference(moduleReference);
    if (refUri == null) return false;
    return modUri.couldBeReferencedBy(refUri);
  }

  public static Result<ModulesManifest> getManifestForDirectory(VirtualFile dotTerraform, UserDataHolder file, Project project) {
    TfToolType toolType = TfExecutorUtilKt.getApplicableToolType(Objects.requireNonNull(dotTerraform.getParent()));

    LOG.debug("Found .terraform directory: " + dotTerraform);
    VirtualFile manifestFile = getTerraformModulesManifestFile(project, dotTerraform);
    if (manifestFile == null) {
      return new Result.Failure<>(HCLLocalize.moduleDetectionErrorNoModulesJsonFound(toolType.getExecutableName()).get());
    }

    LOG.debug("Found manifest.json: " + manifestFile);
    ModulesManifest manifest =
      CachedValuesManager.getManager(project).getCachedValue(file, new ManifestCachedValueProvider(manifestFile.getUrl()));
    if (manifest == null) {
      return new Result.Failure<>(HCLLocalize.moduleDetectionErrorFailedParseModulesJson(toolType.getExecutableName()).get());
    }

    return new Result.Success<>(manifest);
  }

  private static CachedValueProvider.Result<Result<Module>> doGetAsModuleBlock(HCLBlock moduleBlock) {
    String name = UtilKt.getNameElementUnquoted(moduleBlock, 1);
    if (name == null) name = "";
    HCLObject moduleObject = moduleBlock.getObject();
    HCLProperty sourceProperty = moduleObject != null ? moduleObject.findProperty("source") : null;
    HCLExpression sourceVal = sourceProperty != null ? sourceProperty.getValue() : null;
    if (sourceVal == null) {
      return CachedValueProvider.Result.create(
        new Result.Failure<>(HCLLocalize.moduleDetectionErrorNoSourceProperty().get()), moduleBlock);
    }

    PsiFile file = Objects.requireNonNull(moduleBlock.getContainingFile()).getOriginalFile();
    PsiDirectory directory = file.getContainingDirectory();
    if (directory == null) {
      return CachedValueProvider.Result.create(
        new Result.Failure<>(HCLLocalize.moduleDetectionErrorNoContainingDirectory(file.getName()).get()),
        moduleBlock, file);
    }

    TfToolType toolType = TfExecutorUtilKt.getApplicableToolType(directory.getVirtualFile());

    String source = resolveStringValue(sourceVal, new ArrayList<>());
    if (source == null) {
      return CachedValueProvider.Result.create(
        new Result.Failure<>(HCLLocalize.moduleDetectionErrorNoModuleSource().get()), moduleBlock);
    }
    Project project = moduleBlock.getProject();

    VirtualFile dotTerraform = getTerraformDirSomewhere(directory.getVirtualFile(), project);
    if (dotTerraform == null) {
      String err = HCLLocalize.moduleDetectionErrorNoDirFound(toolType.getExecutableName(),
                                                                                          directory.getVirtualFile().getName()).get();
      LOG.warn(err);
      return directoryResult(directory, source, err, moduleBlock);
    }

    ModulesManifest manifest;
    Result<ModulesManifest> manifestResult = getManifestForDirectory(dotTerraform, file, project);
    if (manifestResult instanceof Result.Success<ModulesManifest> success) {
      manifest = success.getValue();
    }
    else {
      String failure = Objects.requireNonNull(manifestResult.getFailureString());
      LOG.warn(failure);
      return directoryResult(directory, source, failure, moduleBlock);
    }

    LOG.debug("All modules from modules.json: " + manifest.getModules());
    ModuleManifest module = null;
    if (isRegistrySource(source, sourceVal)) {
      HCLProperty versionProperty = moduleObject != null ? moduleObject.findProperty(Constants.HCL_VERSION_IDENTIFIER) : null;
      String version = resolveStringValue(versionProperty != null ? versionProperty.getValue() : null, new ArrayList<>());
      VersionConstraint constraint = getVersionConstraint(version);
      if (constraint == null) constraint = VersionConstraint.getAnyVersion();
      List<ModuleManifest> matching = new ArrayList<>();
      for (ModuleManifest it : manifest.getModules()) {
        if (sourceMatch(it.getSource(), source)) matching.add(it);
      }
      module = newestModuleManifest(constraint, matching);
    }
    else {
      Pair<@Nullable String, @Nullable String> pair = getKeyPrefix(directory, dotTerraform, manifest, name, source);

      String keyPrefix = pair.first;
      if (keyPrefix == null) {
        return directoryResult(directory, source, pair.second != null ? pair.second : "Can't determine key prefix",
                               moduleBlock, dotTerraform, manifest.getContext());
      }

      LOG.debug("Searching for module with source '" + source + "' and keyPrefix '" + keyPrefix + "'");
      for (ModuleManifest it : manifest.getModules()) {
        if (sourceMatch(it.getSource(), source) && it.getKey().startsWith(keyPrefix) &&
            !StringUtil.trimStart(it.getKey(), keyPrefix).contains("|")) {
          module = it;
          break;
        }
      }
    }

    if (module == null) return directoryResult(directory, source, null, moduleBlock);

    LOG.debug("Found module " + module);
    String path = FileUtil.toSystemIndependentName(module.getFull());
    VirtualFile relative = manifest.getContext().findFileByRelativePath(path);
    if (relative == null) {
      String err = HCLLocalize.moduleDetectionErrorNoRelativeDirInManifest(path, manifest.getContext()).get();
      LOG.debug(err);
      return directoryResult(directory, source, err, moduleBlock);
    }

    LOG.debug("Absolute module dir: " + relative);
    if (isRelativeSource(source)) {
      Module relativeModule = findRelativeModule(directory, source);
      if (relativeModule != null) {
        LOG.debug("Shortcutting to relative module");
        List<Object> deps = new ArrayList<>(List.of(moduleBlock, directory, dotTerraform, manifest.getContext(), relative));
        deps.addAll(Arrays.asList(getModuleFiles(relativeModule)));
        return CachedValueProvider.Result.create(new Result.Success<>(relativeModule), deps);
      }
    }
    VirtualFile canonical = relative.getCanonicalFile();
    // TODO: Symlink resolving probably would not work on Windows
    if (canonical != null && !canonical.equals(relative)) {
      boolean underRoot = false;
      for (VirtualFile root : getRoots(project)) {
        if (VirtualFileUtil.isAncestor(root, canonical, true)) {
          underRoot = true;
          break;
        }
      }
      if (underRoot) {
        LOG.debug("Replacing module relative path ('" + relative.getName() + "') with canonical: '" + canonical + "'");
        relative = canonical;
      }
    }
    PsiDirectory dir = PsiManager.getInstance(project).findDirectory(relative);
    if (dir == null) {
      String err = HCLLocalize.moduleDetectionErrorNoPsiDir(relative).get();
      LOG.debug(err);
      return directoryResult(directory, source, err, moduleBlock);
    }
    LOG.debug("Module search succeed, directory is " + dir);
    Module mod = Module.getModule(dir);
    if (!mod.getModuleRoot().equals(dir)) {
      LOG.warn("Module not found for directory " + dir.getVirtualFile().getPresentableUrl() + ", for source " + source +
               " but found " + mod.getModuleRoot() + " instead");
    }
    List<Object> deps = new ArrayList<>(List.of(moduleBlock, directory, dotTerraform, manifest.getContext(), relative));
    deps.addAll(Arrays.asList(getModuleFiles(mod)));
    return CachedValueProvider.Result.create(new Result.Success<>(mod), deps);
  }

  /**
   * Resolves an HCL expression of a module block (its `source` or `version`) to string value,
   * following `variable` (its `default`) and `local` references, including string interpolations.
   * <p>
   * Works the same for Terraform and OpenTofu.
   * <p>
   * Returns `null` when the value can't be evaluated (unsupported reference, missing `default`, cyclic reference)
   */
  private static @Nullable String resolveStringValue(@Nullable HCLElement element, List<PsiElement> elementsPath) {
    if (element == null) return null;

    if (elementsPath.contains(element)) {
      return null; //TODO IJPL-166297 implement inspection to prevent cyclic references
    }

    elementsPath.add(element);
    if (element instanceof HCLStringLiteral literal) {
      return resolveStringLiteral(literal, elementsPath);
    }

    PsiElement resolved = null;
    for (PsiReference reference : HCLPsiUtil.getReferencesSelectAware(element)) {
      if (reference instanceof HCLElementLazyReference<?>) {
        resolved = reference.resolve();
        break;
      }
    }
    return resolveReferenceTarget(resolved, elementsPath);
  }

  private static @Nullable String resolveStringLiteral(HCLStringLiteral literal, List<PsiElement> elementsPath) {
    List<Pair<TextRange, String>> fragments = literal.getTextFragments();

    // Plain string with no `${...}` interpolation - it is already the source value: path, registry, git
    if (fragments.stream().noneMatch(it -> isInterpolationFragment(it.second))) {
      return literal.getValue();
    }

    List<Pair<PsiElement, TextRange>> allInjected = InjectedLanguageManager.getInstance(literal.getProject()).getInjectedPsiFiles(literal);
    List<Pair<PsiElement, TextRange>> injectedFiles = new ArrayList<>();
    if (allInjected != null) {
      for (Pair<PsiElement, TextRange> it : allInjected) {
        if (it.first instanceof ILPsiFile) injectedFiles.add(it);
      }
    }

    StringBuilder result = new StringBuilder();
    for (Pair<TextRange, String> fragment : fragments) {
      TextRange range = fragment.first;
      String text = fragment.second;
      if (!isInterpolationFragment(text)) {
        result.append(text);
      }
      else {
        PsiElement injectedFile = null;
        for (Pair<PsiElement, TextRange> it : injectedFiles) {
          if (range.contains(it.second)) {
            injectedFile = it.first;
            break;
          }
        }
        if (injectedFile == null) return null;
        String value = resolveHilExpression(injectedFile, new ArrayList<>(elementsPath));
        if (value == null) return null;
        result.append(value);
      }
    }
    return result.toString();
  }

  private static boolean isInterpolationFragment(String fragment) {
    return fragment.startsWith("${");
  }

  private static @Nullable String resolveHilExpression(@Nullable PsiElement injectedHil, List<PsiElement> elementsPath) {
    if (injectedHil == null) return null;
    String[] result = {null};
    injectedHil.accept(new ILRecursiveVisitor() {
      @Override
      public void visitILVariable(ILVariable o) {
        if (result[0] != null) return;
        PsiElement resolved = null;
        for (PsiReference reference : o.getReferences()) {
          if (reference instanceof HCLElementLazyReference<?>) {
            resolved = reference.resolve();
            break;
          }
        }
        String value = resolveReferenceTarget(resolved, elementsPath);
        if (value != null) {
          result[0] = value;
        }
        else {
          super.visitILVariable(o);
        }
      }
    });
    return result[0];
  }

  private static @Nullable String resolveReferenceTarget(@Nullable PsiElement target, List<PsiElement> elementsPath) {
    if (target instanceof HCLBlock block) return resolveStringValue(new Variable(block).getDefault(), elementsPath);
    if (target instanceof HCLProperty property) return resolveStringValue(property.getValue(), elementsPath);
    if (target instanceof HCLElement element) return resolveStringValue(element, elementsPath);
    return null;
  }

  private static CachedValueProvider.Result<Result<Module>> directoryResult(PsiDirectory directory,
                                                                            String source,
                                                                            @Nullable String err,
                                                                            Object... dependencies) {
    Module module = findRelativeModule(directory, source);
    Result<Module> relativeModule = module != null
                                    ? new Result.Success<>(module)
                                    : new Result.Failure<>(err != null
                                                           ? err
                                                           : HCLLocalize.moduleDetectionErrorNoModuleDirFound(
                                                             directory.getName()).get());
    List<Object> deps = new ArrayList<>(Arrays.asList(dependencies));
    deps.add(directory);
    deps.addAll(Arrays.asList(getVFSChainOrVFS(directory)));
    deps.addAll(Arrays.asList(getModuleFiles(relativeModule.getValue())));
    return CachedValueProvider.Result.create(relativeModule, deps);
  }

  private static @Nullable ModuleManifest newestModuleManifest(VersionConstraint constraint, List<ModuleManifest> modules) {
    if (modules.isEmpty()) return null;
    if (modules.size() == 1) {
      ModuleManifest candidate = modules.get(0);
      Version version = Version.parseOrNull(candidate.getVersion());
      if (version == null) return null;
      if (constraint.check(version)) return candidate;
      return null;
    }

    TreeMap<Version, ModuleManifest> versions = new TreeMap<>();
    for (ModuleManifest module : modules) {
      Version version = Version.parseOrNull(module.getVersion());
      if (version == null) {
        // ignore modules with incorrect versions
      }
      else {
        versions.put(version, module);
      }
    }
    for (Map.Entry<Version, ModuleManifest> entry : versions.descendingMap().entrySet()) {
      if (constraint.check(entry.getKey())) return entry.getValue();
    }
    return null;
  }

  public static @Nullable VersionConstraint getVersionConstraint(@Nullable String constraint) {
    return getVersionConstraint(constraint, true);
  }

  public static @Nullable VersionConstraint getVersionConstraint(@Nullable String constraint, boolean report) {
    if (constraint == null || constraint.isBlank()) return VersionConstraint.getAnyVersion();
    try {
      return VersionConstraint.parse(constraint.replace(CompletionUtilCore.DUMMY_IDENTIFIER_TRIMMED, "0"));
    }
    catch (MalformedConstraintException e) {
      if (constraint.contains(CompletionUtilCore.DUMMY_IDENTIFIER_TRIMMED)) return null;
      if (report) {
        logErrorAndFailInInternalMode(Application.get(), "Cannot parse version constraint '" + constraint + "'", e);
      }
      return null;
    }
  }

  // Based on configs/configload/source_addr.go:isLocalSourceAddr
  private static boolean isRelativeSource(String source) {
    if (source.startsWith("./")) return true;
    if (source.startsWith("../")) return true;
    if (source.startsWith(".\\")) return true;
    if (source.startsWith("..\\")) return true;
    return false;
  }

  private static final Key<Boolean> IsRegistrySourceKey = Key.create("TF.IsRegistrySource");
  private static final Object[] IsRegistrySourceLock = new Object[16];

  static {
    for (int i = 0; i < IsRegistrySourceLock.length; i++) {
      IsRegistrySourceLock[i] = new Object();
    }
  }

  private static boolean isRegistrySource(String source, PsiElement element) {
    Boolean result = element.getUserData(IsRegistrySourceKey);
    if (result != null) return result;
    synchronized (IsRegistrySourceLock[Math.floorMod(source.hashCode(), IsRegistrySourceLock.length)]) {
      result = element.getUserData(IsRegistrySourceKey);
      if (result == null) {
        result = RegistryModuleUtil.parseRegistryModule(source) != null;
      }
      element.putUserData(IsRegistrySourceKey, result);
    }
    return result;
  }

  private static PsiElement[] getModuleFiles(@Nullable Module module) {
    if (module == null) return PsiElement.EMPTY_ARRAY;
    PsiFileSystemItem item = module.getModuleRoot();
    if (item instanceof PsiDirectory directory) {
      PsiFile[] files = directory.getFiles();
      PsiElement[] result = new PsiElement[files.length + 1];
      result[0] = directory;
      System.arraycopy(files, 0, result, 1, files.length);
      return result;
    }
    return new PsiElement[]{item};
  }

  private static Object[] getVFSChainOrVFS(PsiDirectory directory) {
    List<VirtualFile> parents = ModuleDetectionUtilKt.getVFSParents(directory);
    if (parents.isEmpty()) {
      return new Object[]{VirtualFileManager.getInstance()};
    }
    return parents.toArray();
  }


  private static @Nullable VirtualFile getTerraformModulesManifestFile(Project project, VirtualFile dotTerraform) {
    boolean underRoot = false;
    for (VirtualFile root : getRoots(project)) {
      if (VirtualFileUtil.isAncestor(root, dotTerraform, false)) {
        underRoot = true;
        break;
      }
    }
    if (!underRoot) {
      LOG.warn("Dir " + dotTerraform + " is not under project root nor any module content roots");
      return null;
    }
    if (!dotTerraform.isValid() || !dotTerraform.exists()) return null;

    VirtualFile file = dotTerraform.findFileByRelativePath("modules/modules.json");
    if (file == null || !file.exists() || file.isDirectory() || !file.isValid()) {
      return null;
    }
    return file;
  }

  public static class ManifestCachedValueProvider implements CachedValueProvider<ModulesManifest> {
    private final String fileUrl;

    public ManifestCachedValueProvider(String fileUrl) {
      this.fileUrl = fileUrl;
    }

    @Override
    public CachedValueProvider.@Nullable Result<ModulesManifest> compute() {
      VirtualFile file = VirtualFileManager.getInstance().findFileByUrl(fileUrl);
      if (file == null) return null;
      if (!file.isValid() || !file.exists() || file.isDirectory()) {
        return CachedValueProvider.Result.create(null, file);
      }
      ModulesManifest parsed = parseManifest(file);
      return CachedValueProvider.Result.create(parsed, file);
    }
  }

  private static @Nullable ModulesManifest parseManifest(VirtualFile file) {
    LOG.debug("Parsing manifest file " + file);
    VirtualFile parent = file.getParent();
    VirtualFile grandParent = parent != null ? parent.getParent() : null;
    VirtualFile context = grandParent != null ? grandParent.getParent() : null;
    if (context == null) return null;
    Application application = Application.get();
    try (InputStream stream = file.getInputStream()) {
      JsonElement element = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
      JsonObject json = element instanceof JsonObject jsonObject ? jsonObject : null;
      if (json == null) {
        logErrorAndFailInInternalMode(application, "In file '" + file + "' no JSON found", null);
        return null;
      }
      List<ModuleManifest> modules = new ArrayList<>();
      JsonArray array = ExtensionsKt.array(json, "Modules");
      if (array != null) {
        for (JsonElement it : array) {
          if (!(it instanceof JsonObject obj)) continue;
          modules.add(new ModuleManifest(
            orEmpty(ExtensionsKt.string(obj, "Source")),
            orEmpty(ExtensionsKt.string(obj, "Key")),
            orEmpty(ExtensionsKt.string(obj, "Version")),
            orEmpty(ExtensionsKt.string(obj, "Dir")),
            orEmpty(ExtensionsKt.string(obj, "Root"))
          ));
        }
      }
      return new ModulesManifest(context, modules);
    }
    catch (Throwable e) {
      logErrorAndFailInInternalMode(application, "Failed to parse file '" + file + "'", e);
    }
    return null;
  }

  private static String orEmpty(@Nullable String s) {
    return s != null ? s : "";
  }

  private static void logErrorAndFailInInternalMode(Application application, String msg, @Nullable Throwable e) {
    if (e instanceof ProcessCanceledException processCanceledException) throw processCanceledException;

    String msg2 = e == null ? msg : msg + ": " + e.getMessage();
    if (e == null) {
      LOG.error(msg2);
    }
    else {
      LOG.error(msg2, e);
    }
    if (application.isInternal()) {
      throw new AssertionError(msg2, e);
    }
  }

  private static @Nullable Module findRelativeModule(PsiDirectory directory, String source) {
    // Prefer local file paths over loaded modules.
    // TODO: Consider removing that
    // Used in tests

    VirtualFile relative = directory.getVirtualFile().findFileByRelativePath(source);
    if (relative == null) return null;
    if (!relative.exists() || !relative.isDirectory()) return null;
    PsiDirectory relativeDirectory = directory.getManager().findDirectory(relative);
    return relativeDirectory != null ? Module.getModule(relativeDirectory) : null;
  }

  private static Pair<@Nullable String, @Nullable String> getKeyPrefix(PsiDirectory directory,
                                                                       VirtualFile dotTerraform,
                                                                       ModulesManifest manifest,
                                                                       String name,
                                                                       String source) {
    // Check whether current dir is a module itself
    String relativeToDotTerraform = VirtualFileUtil.getRelativePath(directory.getVirtualFile(), dotTerraform);
    VirtualFile dotTerraformParent = dotTerraform.getParent();
    String relativeToRoot = dotTerraformParent != null ? VirtualFileUtil.getRelativePath(directory.getVirtualFile(), dotTerraformParent) : null;
    TfToolType toolType = TfExecutorUtilKt.getApplicableToolType(directory.getVirtualFile());
    if (relativeToDotTerraform != null) {
      ModuleManifest currentModule = null;
      for (ModuleManifest it : manifest.getModules()) {
        if (it.getFull().equals(".terraform/" + relativeToDotTerraform)) {
          currentModule = it;
          break;
        }
      }
      if (currentModule != null) {
        if (manifest.isTerraform012OrNewer()) {
          return Pair.create(currentModule.getKey() + '.', null);
        }
        else {
          return Pair.create(currentModule.getKey() + '|', null);
        }
      }
      else {
        String err = HCLLocalize.moduleDetectionErrorNoPathFound(relativeToDotTerraform,
                                                                                             toolType.getExecutableName()).get();
        LOG.info(err);
        return Pair.create(null, err);
      }
    }
    else if (relativeToRoot != null && !relativeToRoot.isEmpty() && manifest.isTerraform012OrNewer()) {
      // Relative submodule
      ModuleManifest currentModule = null;
      for (ModuleManifest it : manifest.getModules()) {
        if (it.getFull().equals(relativeToRoot)) {
          currentModule = it;
          break;
        }
      }
      if (currentModule != null) {
        return Pair.create(currentModule.getKey() + '.', null);
      }
      else {
        String err = HCLLocalize.moduleDetectionErrorNoRelativePathFound(relativeToRoot,
                                                                                                     toolType.getExecutableName()).get();
        LOG.info(err);
        return Pair.create(null, err);
      }
    }
    else {
      if (manifest.isTerraform012OrNewer()) {
        return Pair.create(name, null);
      }
      else {
        // Module referenced from root key would be '1.$NAME;$SOURCE' or '1.$NAME;$SOURCE.$VERSION'
        return Pair.create("1." + name + ";" + source, null);
      }
    }
  }

  public static @Nullable VirtualFile getTerraformDirSomewhere(@Nullable VirtualFile virtualFile, Project project) {
    if (virtualFile == null) return null;
    for (VirtualFile parent : ModuleDetectionUtilKt.getVFSParents(virtualFile, project)) {
      if (!parent.isDirectory()) continue;
      VirtualFile child = parent.findChild(TfDirectoryExcludeServiceKt.TF_DIRECTORY_NAME);
      if (child != null && child.isDirectory()) return child;
    }
    return null;
  }

  public static @Nullable VirtualFile findModuleRoot(PsiFileSystemItem context) {
    String terraformExtension = TerraformFileType.INSTANCE.getDefaultExtension();
    String openTofuExtension = OpenTofuFileType.INSTANCE.getDefaultExtension();
    String hclExtension = HclFileType.INSTANCE.getDefaultExtension();
    for (VirtualFile it : ModuleDetectionUtilKt.getVFSParents(context)) {
      if (!it.isDirectory()) continue;
      for (VirtualFile file : Objects.requireNonNull(it.getChildren())) {
        String extension = file.getExtension();
        if (extension == null) continue;
        extension = extension.toLowerCase(Locale.ROOT);
        if (extension.equals(terraformExtension) || extension.equals(openTofuExtension) || extension.equals(hclExtension)) {
          return it;
        }
      }
    }
    return null;
  }

  private static VirtualFile[] getRoots(Project project) {
    return ProjectRootManager.getInstance(project).getContentRootsFromAllModules();
  }
}
