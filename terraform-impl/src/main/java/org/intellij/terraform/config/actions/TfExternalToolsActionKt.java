// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.project.ui.notification.NotificationService;
import consulo.project.ui.notification.NotificationType;
import consulo.terraform.localize.HCLLocalize;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.TfConstants;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.Set;

public final class TfExternalToolsActionKt {
  private TfExternalToolsActionKt() {
  }

  public static boolean isTfOrTofuAvailable(VirtualFile file) {
    if (!file.isInLocalFileSystem()) return false;

    if (file.isDirectory()) {
      VirtualFile[] children = file.getChildren();
      if (children == null) return false;
      for (VirtualFile child : children) {
        if (!child.isDirectory() && UtilKt.isTfOrTofuFile(child)) return true;
      }
      return false;
    }
    return UtilKt.isTfOrTofuFile(file);
  }

  public static void notifyUntrustedProject(String title, Project project) {
    NotificationService.getInstance()
      .newOfType(TfConstants.getNotificationGroup(), NotificationType.WARNING)
      .title(LocalizeValue.of(title))
      .content(HCLLocalize.terraformExecutionUntrustedProject())
      .notify(project);
  }

  public static void notifyError(String title, Project project, @Nullable Throwable ex) {
    Set<String> messages = new LinkedHashSet<>();
    for (Throwable current = ex; current != null; current = current.getCause()) {
      String message = current.getMessage();
      if (message != null) {
        messages.add(message);
      }
    }
    NotificationService.getInstance()
      .newOfType(TfConstants.getNotificationGroup(), NotificationType.ERROR)
      .title(LocalizeValue.of(title))
      .content(LocalizeValue.of(String.join("\n", messages)))
      .notify(project);
  }
}
