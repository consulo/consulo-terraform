// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.local;

import consulo.annotation.component.ExtensionImpl;
import consulo.logging.Logger;
import consulo.module.content.ProjectFileIndex;
import consulo.project.Project;
import consulo.project.ProjectManager;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.event.AsyncFileListener;
import consulo.virtualFileSystem.event.VFileEvent;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.Objects;

@ExtensionImpl
public class LocalSchemaVfsListener implements AsyncFileListener {
  private static final Logger LOG = Logger.getInstance(TfLocalSchemaService.class);

  @Override
  public @Nullable ChangeApplier prepareChange(List<? extends VFileEvent> events) {
    if (!TfLocalSchemaServiceKt.getBuildLocalMetadataAutomatically()) return null;
    List<VFileEvent> lockFiles = new ArrayList<>();
    for (VFileEvent event : events) {
      if (TfLocalSchemaServiceKt.isTfLock(event.getFile())) lockFiles.add(event);
    }
    if (lockFiles.isEmpty()) return null;
    LOG.info("LocalSchemaVfsListener: " + events);
    return new ChangeApplier() {
      @Override
      public void afterVfsChange() {
        LOG.info("LocalSchemaVfsListener after: " + events);

        Set<VirtualFile> files = new LinkedHashSet<>();
        for (VFileEvent event : lockFiles) {
          VirtualFile file = event.getFile();
          if (file != null) files.add(file);
        }
        Map<Project, Set<VirtualFile>> projectFiles = new LinkedHashMap<>();
        Project[] openProjects = ProjectManager.getInstance().getOpenProjects();
        for (Project project : openProjects) {
          projectFiles.put(project, new LinkedHashSet<>());
        }
        for (VirtualFile file : files) {
          for (Project project : openProjects) {
            if (!isInProject(project, file)) continue;
            Objects.requireNonNull(projectFiles.get(project)).add(file);
          }
        }

        Set<VirtualFile> lostFiles = new LinkedHashSet<>();
        for (VirtualFile file : files) {
          boolean inAnyProject = false;
          for (Project project : openProjects) {
            if (isInProject(project, file)) {
              inAnyProject = true;
              break;
            }
          }
          if (!inAnyProject) lostFiles.add(file);
        }

        for (Map.Entry<Project, Set<VirtualFile>> entry : projectFiles.entrySet()) {
          Set<VirtualFile> pfiles = new LinkedHashSet<>(entry.getValue());
          pfiles.addAll(lostFiles);
          entry.getKey().getInstance(TfLocalSchemaService.class).scheduleModelRebuild(pfiles);
        }
      }
    };
  }

  static boolean isInProject(Project project, VirtualFile file) {
    ProjectFileIndex fileIndex = ProjectFileIndex.getInstance(project);
    return fileIndex.isInContent(file) || fileIndex.isInLibrary(file);
  }
}
