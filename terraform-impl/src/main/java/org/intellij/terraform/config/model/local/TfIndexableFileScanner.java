// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.local;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.ReadAction;
import consulo.logging.Logger;
import consulo.module.content.ProjectFileIndex;
import consulo.project.Project;
import consulo.project.startup.BackgroundStartupActivity;
import consulo.ui.UIAccess;
import consulo.virtualFileSystem.VirtualFile;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Scans the project content on project open: schedules the local model build for every lock file and
 * excludes {@code .terraform} directories (there is no project file scanner extension point, so the content is iterated once
 * by a background startup activity).
 */
@ExtensionImpl
public class TfIndexableFileScanner implements BackgroundStartupActivity {
  private static final Logger Log = Logger.getInstance(TfIndexableFileScanner.class);

  @Override
  public void runActivity(Project project, UIAccess uiAccess) {
    Set<VirtualFile> locks = new LinkedHashSet<>();
    List<VirtualFile> terraformDirs = new ArrayList<>();
    boolean buildAutomatically = TfLocalSchemaServiceKt.getBuildLocalMetadataAutomatically();
    ReadAction.run(() -> {
      if (project.isDisposed()) return;
      ProjectFileIndex.getInstance(project).iterateContent(fileOrDir -> {
        if (buildAutomatically && TfLocalSchemaServiceKt.isTfLock(fileOrDir)) {
          Log.info("Scanning local schema: " + fileOrDir);
          locks.add(fileOrDir);
        }
        if (TfDirectoryExcludeServiceKt.isValidTfDirectory(fileOrDir)) {
          Log.info("Excluding .terraform directory: " + fileOrDir);
          terraformDirs.add(fileOrDir);
        }
        return true;
      });
    });
    if (project.isDisposed()) return;
    if (!locks.isEmpty()) {
      project.getInstance(TfLocalSchemaService.class).scheduleModelRebuild(locks);
    }
    if (!terraformDirs.isEmpty()) {
      project.getInstance(TfDirectoryExcludeService.class).excludeTerraformDirs(terraformDirs);
    }
  }
}
