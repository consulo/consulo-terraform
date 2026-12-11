// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.project.Project;
import consulo.project.ui.notification.NotificationService;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.TfConstants;
import org.intellij.terraform.install.TfToolType;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

public final class TfToolPathDetectorKt {
  private TfToolPathDetectorKt() {
  }

  public static void showIncorrectPathNotification(Project project, TfToolType toolType) {
    String toolPath = toolType.getToolSettings(project).getToolPath();
    NotificationService.getInstance()
      .newError(TfConstants.getNotificationGroup())
      .title(HCLLocalize.runConfigurationTerraformPathTitle(toolType.getDisplayName()))
      .content(HCLLocalize.runConfigurationTerraformPathIncorrect(toolPath.isEmpty() ? toolType.getExecutableName() : toolPath,
                                                                   toolType.getDisplayName()))
      .addAction(new OpenSettingsAction())
      .notify(project);
  }

  public static boolean isValidExecutable(Path path) {
    return !path.toString().isBlank() && Files.isRegularFile(path) && Files.isExecutable(path);
  }

  public static boolean isValidExecutablePath(String path) {
    if (path.isBlank()) return false;

    Path nioPath;
    try {
      nioPath = Path.of(path);
    }
    catch (InvalidPathException e) {
      return false;
    }
    return isValidExecutable(nioPath);
  }
}
