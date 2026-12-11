// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import consulo.project.ui.notification.NotificationGroup;
import consulo.terraform.localize.HCLLocalize;

public final class TfConstants {
  public static final NotificationGroup NOTIFICATION_GROUP =
    NotificationGroup.toolWindowGroup("Terraform Execution", HCLLocalize.notificationGroupTerraformExecution(), "Run");

  public static NotificationGroup getNotificationGroup() {
    return NOTIFICATION_GROUP;
  }

  private TfConstants() {
  }
}
