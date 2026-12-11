// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.local;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.application.Application;
import consulo.application.ReadAction;
import consulo.application.util.concurrent.AppExecutorUtil;
import consulo.component.ProcessCanceledException;
import consulo.content.base.ExcludedContentFolderTypeProvider;
import consulo.logging.Logger;
import consulo.module.Module;
import consulo.module.content.ProjectFileIndex;
import consulo.module.content.layer.ContentEntry;
import consulo.module.content.util.ModuleRootModificationUtil;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;

// Inspired by the local actions file change listener of the GitHub plugin
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public class TfDirectoryExcludeService {
  private static final Logger Log = Logger.getInstance(TfDirectoryExcludeService.class);

  private final Project project;

  private final Queue<List<VirtualFile>> queue = new ConcurrentLinkedQueue<>();
  // sequential processing of the queued directories (replacement of the coroutine channel consumer)
  private final ExecutorService executor = AppExecutorUtil.createBoundedApplicationPoolExecutor("TfDirectoryExcludeService", 1);

  @Inject
  public TfDirectoryExcludeService(Project project) {
    this.project = project;
  }

  public Project getProject() {
    return project;
  }

  public void excludeTerraformDirs(List<VirtualFile> terraformDirs) {
    queue.add(terraformDirs);
    try {
      executor.execute(this::processQueue);
    }
    catch (Exception e) {
      Log.warn("Failed to exclude directories: " + terraformDirs, e);
    }
  }

  private void processQueue() {
    if (project.isDisposed()) {
      queue.clear();
      return;
    }
    try {
      List<VirtualFile> files = receiveAllAvailable();
      if (!files.isEmpty()) {
        process(files);
      }
    }
    catch (ProcessCanceledException e) {
      throw e;
    }
    catch (Exception e) {
      Log.warn("Failed to exclude directories", e);
    }
  }

  private List<VirtualFile> receiveAllAvailable() {
    List<VirtualFile> files = new ArrayList<>();
    List<VirtualFile> remaining;
    while ((remaining = queue.poll()) != null) {
      files.addAll(remaining);
    }
    return files;
  }

  private void process(List<VirtualFile> files) {
    List<VirtualFile> validTerraformDirs = new ArrayList<>(new LinkedHashSet<>(
      files.stream().filter(TfDirectoryExcludeServiceKt::isValidTfDirectory).toList()));
    if (validTerraformDirs.isEmpty()) return;

    Map<ModuleContentRoot, List<String>> groupedFolders = ReadAction.compute(() -> {
      if (project.isDisposed()) return Map.of();
      ProjectFileIndex fileIndex = ProjectFileIndex.getInstance(project);
      List<VirtualFile> dirsToExclude = validTerraformDirs.stream().filter(it -> !fileIndex.isExcluded(it)).toList();
      if (dirsToExclude.isEmpty()) return Map.of();

      Map<ModuleContentRoot, List<String>> result = new LinkedHashMap<>();
      for (VirtualFile dir : dirsToExclude) {
        Module module = fileIndex.getModuleForFile(dir);
        if (module == null) continue;
        VirtualFile contentRoot = fileIndex.getContentRootForFile(dir);
        if (contentRoot == null) continue;

        ModuleContentRoot key = new ModuleContentRoot(module, contentRoot);
        result.computeIfAbsent(key, k -> new ArrayList<>()).add(dir.getUrl());
      }
      return result;
    });
    if (groupedFolders.isEmpty()) return;

    Application.get().invokeLater(() -> {
      if (project.isDisposed()) return;
      for (Map.Entry<ModuleContentRoot, List<String>> entry : groupedFolders.entrySet()) {
        ModuleContentRoot key = entry.getKey();
        if (key.module().isDisposed()) continue;
        ModuleRootModificationUtil.updateModel(key.module(), model -> {
          ContentEntry contentEntry = findContentEntry(model.getContentEntries(), key.contentRoot());
          if (contentEntry == null) return;
          for (String url : entry.getValue()) {
            contentEntry.addFolder(url, ExcludedContentFolderTypeProvider.getInstance());
          }
        });
      }
    });
  }

  private static @Nullable ContentEntry findContentEntry(ContentEntry[] entries, VirtualFile contentRoot) {
    for (ContentEntry entry : entries) {
      if (contentRoot.equals(entry.getFile())) return entry;
    }
    return null;
  }

  private record ModuleContentRoot(Module module, VirtualFile contentRoot) {
  }
}
