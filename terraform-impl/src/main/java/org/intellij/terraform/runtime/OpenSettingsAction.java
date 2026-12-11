// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.ide.setting.ShowSettingsUtil;
import consulo.project.Project;
import consulo.project.ui.notification.Notification;
import consulo.project.ui.notification.NotificationAction;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.ex.action.AnActionEvent;

public class OpenSettingsAction extends NotificationAction {
  public OpenSettingsAction() {
    super(HCLLocalize.terraformOpenSettings());
  }

  @Override
  public void actionPerformed(AnActionEvent e, Notification notification) {
    notification.expire();
    ShowSettingsUtil.getInstance().showSettingsDialog(e.getData(Project.KEY), TfToolConfigurable.class);
  }
}
