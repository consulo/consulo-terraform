// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.annotation.component.ServiceImpl;
import consulo.application.progress.ProgressIndicator;
import consulo.application.progress.ProgressManager;
import consulo.process.PathEnvironmentVariableUtil;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.util.io.FileUtil;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.intellij.terraform.install.TfToolType;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

@ServiceImpl
@Singleton
public class TfToolPathDetectorImpl implements TfToolPathDetector {
  private final Project project;

  @Inject
  public TfToolPathDetectorImpl(Project project) {
    this.project = project;
  }

  public Project getProject() {
    return project;
  }

  @Override
  public boolean detectAndVerifyTool(TfToolType toolType, boolean overrideExistingValue) {
    if (overrideExistingValue || toolType.getToolSettings(project).getToolPath().isBlank()) {
      ProgressIndicator indicator = ProgressManager.getInstance().getProgressIndicator();
      if (indicator != null) {
        indicator.setText(HCLLocalize.progressTitleDetectingTerraformExecutable(toolType.getDisplayName()));
      }
      detectToolAndUpdateSettings(toolType);
    }
    return TfToolPathDetectorKt.isValidExecutablePath(toolType.getToolSettings(project).getToolPath());
  }

  private TfToolSettings detectToolAndUpdateSettings(TfToolType toolType) {
    TfToolSettings settings = toolType.getToolSettings(project);
    String execName = toolType.getExecutableName();
    if (!execName.isBlank()) {
      String detectedPath = detect(execName);
      if (detectedPath != null && !detectedPath.isEmpty()) {
        settings.setToolPath(detectedPath);
      }
    }
    return settings;
  }

  @Override
  public @Nullable String detect(String path) {
    Path filePath;
    try {
      filePath = Path.of(path);
    }
    catch (InvalidPathException e) {
      return null;
    }
    if (TfToolPathDetectorKt.isValidExecutable(filePath)) {
      return path;
    }
    Path fileNamePath = filePath.getFileName();
    if (fileNamePath == null) return null;
    String fileName = FileUtil.getNameWithoutExtension(fileNamePath.toString());
    // the executable is looked up in PATH of the local machine
    File exeFile = PathEnvironmentVariableUtil.findInPath(fileName);
    if (exeFile == null) return null;
    Path exePath = exeFile.toPath();
    return TfToolPathDetectorKt.isValidExecutable(exePath) ? exePath.toAbsolutePath().toString() : null;
  }
}
