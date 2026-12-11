// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.ui.ex.action.AnActionWithSyncUpdate;
import consulo.application.dumb.DumbAware;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.DefaultActionGroup;
import consulo.ui.image.Image;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.config.util.TfExecutorUtilKt;
import org.intellij.terraform.install.TfToolType;

public abstract class TfExternalToolsActionGroup extends DefaultActionGroup implements DumbAware, AnActionWithSyncUpdate {
  private final TfToolType toolType;

  protected TfExternalToolsActionGroup(LocalizeValue text, LocalizeValue description, Image icon, TfToolType toolType) {
    super(text, description, icon);
    setPopup(true);
    this.toolType = toolType;
  }

  @Override
  public void update(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    VirtualFile file = e.getData(VirtualFile.KEY);
    e.getPresentation().setEnabledAndVisible(project != null &&
                                             file != null &&
                                             TfExternalToolsActionKt.isTfOrTofuAvailable(file) &&
                                             toolType == TfExecutorUtilKt.getApplicableToolType(file));
  }
}
