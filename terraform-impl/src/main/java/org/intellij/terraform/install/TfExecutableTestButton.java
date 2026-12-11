// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.install;

import consulo.application.Application;
import consulo.disposer.Disposable;
import consulo.localize.LocalizeValue;
import consulo.logging.Logger;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.Button;
import consulo.ui.Component;
import consulo.ui.Label;
import consulo.ui.PseudoComponent;
import consulo.ui.TextBox;
import consulo.ui.UIAccess;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.HorizontalLayout;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.runtime.TfToolPathDetector;
import org.intellij.terraform.runtime.TfToolPathDetectorKt;
import org.jspecify.annotations.Nullable;

import java.util.regex.Pattern;

/**
 * "Test" button of a tool executable: detects the executable when the path is not valid and shows its version.
 * Installing (downloading) a missing tool is not supported.
 */
public class TfExecutableTestButton implements PseudoComponent {
  private static final Logger LOG = Logger.getInstance(TfExecutableTestButton.class);

  private static final Pattern VERSION_REGEX = Pattern.compile("^v*(\\d+)(\\.\\d+)*(\\.\\d+)*-?\\S*$");

  private final Project project;
  private final TfToolType toolType;
  private final TextBox fieldToUpdate;

  private final Button button;
  private final Label resultLabel = Label.create();
  private final HorizontalLayout layout = HorizontalLayout.create();

  private volatile boolean disposed;

  @RequiredUIAccess
  public TfExecutableTestButton(Project project, TfToolType toolType, TextBox fieldToUpdate, @Nullable Disposable parentDisposable) {
    this.project = project;
    this.toolType = toolType;
    this.fieldToUpdate = fieldToUpdate;

    if (parentDisposable != null) {
      consulo.disposer.Disposer.register(parentDisposable, () -> disposed = true);
    }

    button = Button.create(HCLLocalize.toolTestbuttonText(), event -> runTest());

    layout.add(button);
    layout.add(resultLabel);

    updateTestButton(fieldToUpdate.getValue());
  }

  @Override
  @RequiredUIAccess
  public Component getComponent() {
    return layout;
  }

  @RequiredUIAccess
  public void setText(String text) {
    button.setText(LocalizeValue.of(text));
  }

  @RequiredUIAccess
  private void runTest() {
    button.setEnabled(false);
    resultLabel.setText(HCLLocalize.toolTestresultlabelProgresstitle());
    resultLabel.setImage(PlatformIconGroup.actionsBuildloadchanges());

    UIAccess uiAccess = UIAccess.current();
    String currentPath = StringUtil.notNullize(fieldToUpdate.getValue());

    Application.get().executeOnPooledThread(() -> {
      String result = null;
      Exception exception = null;
      try {
        result = validateAndTestAction(currentPath, uiAccess);
      }
      catch (Exception e) {
        LOG.warn(e);
        exception = e;
      }

      String finalResult = result;
      Exception finalException = exception;
      uiAccess.give(() -> {
        if (disposed) return;

        updateTestButton(fieldToUpdate.getValue());

        if (finalResult == null || finalResult.isEmpty()) {
          resultLabel.setText(HCLLocalize.toolTestresultlabelNotFound(toolType.getDisplayName()));
        }
        else {
          resultLabel.setText(finalResult);
        }
        if (finalResult != null && !finalResult.isEmpty()) {
          resultLabel.setImage(PlatformIconGroup.generalInspectionsok());
        }
        else if (finalException != null || finalResult == null || finalResult.isEmpty()) {
          resultLabel.setImage(PlatformIconGroup.generalBalloonwarning());
        }
        else {
          resultLabel.setImage(null);
        }

        button.setEnabled(true);
      });
    });
  }

  private String validateAndTestAction(String currentPath, UIAccess uiAccess) throws Exception {
    String resolvedPath;
    if (TfToolPathDetectorKt.isValidExecutablePath(currentPath)) {
      resolvedPath = currentPath;
    }
    else {
      String detectedPath = StringUtil.notNullize(TfToolPathDetector.getInstance(project).detect(toolType.getExecutableName()));
      if (!detectedPath.isBlank()) {
        uiAccess.giveAndWait(() -> {
          if (!disposed) fieldToUpdate.setValue(detectedPath);
        });
      }
      resolvedPath = detectedPath;
    }
    if (resolvedPath.isBlank()) return "";

    String versionOutput = TfToolsUtilKt.getToolVersion(project, toolType, resolvedPath);
    String versionLine = versionOutput.lines().findFirst().map(String::trim).orElse(null);
    if (versionLine != null) {
      for (String it : versionLine.split(" ")) {
        if (VERSION_REGEX.matcher(it).matches()) {
          return it;
        }
      }
    }
    throw new IllegalStateException(HCLLocalize.toolExecutorUnrecognizedVersion(toolType.getExecutableName()).get());
  }

  @RequiredUIAccess
  public String updateTestButton(@Nullable String toolPath) {
    if (toolPath == null || toolPath.isEmpty()) {
      resultLabel.setImage(PlatformIconGroup.generalBalloonwarning());
      resultLabel.setText(HCLLocalize.toolTestresultlabelNotFound(toolType.getDisplayName()));
      button.setText(HCLLocalize.toolDetectandtestbuttonText());
    }
    else {
      resultLabel.setImage(null);
      resultLabel.setText("");
      button.setText(HCLLocalize.toolTestbuttonText());
    }
    return toolPath != null ? toolPath : "";
  }
}
