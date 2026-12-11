// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.util;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.application.progress.Task;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.virtualFileSystem.RefreshQueue;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.VirtualFileManager;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

@Singleton
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
public class TfExecutorService {
  private final Project project;

  @Inject
  public TfExecutorService(Project project) {
    this.project = project;
  }

  public Project getProject() {
    return project;
  }

  public void executeInBackground(TfExecutor executor) {
    Task.Backgroundable.queue(project, LocalizeValue.of(executor.getPresentableName()), indicator -> {
      TfExecutorUtilKt.executeSuspendable(executor);
      String workDirectory = executor.getWorkDirectory();
      if (workDirectory != null) {
        VirtualFile workDirectoryFile = VirtualFileManager.getInstance().findFileByUrl("file://" + workDirectory);
        if (workDirectoryFile != null) {
          RefreshQueue.getInstance().refresh(true, true, null, workDirectoryFile);
        }
      }
    });
  }
}
