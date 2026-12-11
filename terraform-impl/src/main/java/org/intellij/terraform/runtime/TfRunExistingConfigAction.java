// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.execution.ProgramRunnerUtil;
import consulo.execution.RunManager;
import consulo.execution.RunnerAndConfigurationSettings;
import consulo.execution.executor.DefaultRunExecutor;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.action.AnAction;
import consulo.ui.ex.action.AnActionEvent;

public class TfRunExistingConfigAction extends AnAction {
  private final RunnerAndConfigurationSettings settings;

  public TfRunExistingConfigAction(RunnerAndConfigurationSettings settings) {
    this.settings = settings;
    getTemplatePresentation().setText(LocalizeValue.of(settings.getName()));
  }

  @Override
  @RequiredUIAccess
  public void actionPerformed(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    if (project == null) return;

    RunManager runManager = RunManager.getInstance(project);
    runManager.setSelectedConfiguration(settings);
    ProgramRunnerUtil.executeConfiguration(settings, DefaultRunExecutor.getRunExecutorInstance());
  }
}
