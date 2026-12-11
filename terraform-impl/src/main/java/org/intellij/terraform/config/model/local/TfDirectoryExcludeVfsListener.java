// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.local;

import consulo.annotation.component.ExtensionImpl;
import consulo.project.Project;
import consulo.project.ProjectManager;
import consulo.virtualFileSystem.StandardFileSystems;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.VirtualFileSystem;
import consulo.virtualFileSystem.event.AsyncFileListener;
import consulo.virtualFileSystem.event.VFileCreateEvent;
import consulo.virtualFileSystem.event.VFileEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@ExtensionImpl
public class TfDirectoryExcludeVfsListener implements AsyncFileListener {
  @Override
  public @Nullable ChangeApplier prepareChange(List<? extends VFileEvent> events) {
    List<String> terraformPaths = new ArrayList<>();
    for (VFileEvent event : events) {
      if (event instanceof VFileCreateEvent createEvent &&
          createEvent.isDirectory() &&
          createEvent.getChildName().equals(TfDirectoryExcludeServiceKt.TF_DIRECTORY_NAME)) {
        terraformPaths.add(createEvent.getPath());
      }
    }
    if (terraformPaths.isEmpty()) return null;

    return new ChangeApplier() {
      @Override
      public void afterVfsChange() {
        VirtualFileSystem fileSystem = StandardFileSystems.local();
        List<VirtualFile> terraformDirs = new ArrayList<>();
        for (String path : terraformPaths) {
          VirtualFile dir = fileSystem.findFileByPath(path);
          if (dir != null) terraformDirs.add(dir);
        }

        Project[] projects = ProjectManager.getInstance().getOpenProjects();
        for (Project project : projects) {
          List<VirtualFile> dirsToExclude = new ArrayList<>();
          for (VirtualFile dir : terraformDirs) {
            if (LocalSchemaVfsListener.isInProject(project, dir)) dirsToExclude.add(dir);
          }

          if (!dirsToExclude.isEmpty()) {
            project.getInstance(TfDirectoryExcludeService.class).excludeTerraformDirs(dirsToExclude);
          }
        }
      }
    };
  }
}
