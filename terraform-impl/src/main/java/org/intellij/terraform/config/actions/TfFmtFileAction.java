// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.annotation.component.ActionImpl;
import consulo.application.Application;
import consulo.document.FileDocumentManager;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.project.ui.notification.NotificationService;
import consulo.project.ui.notification.NotificationType;
import consulo.terraform.localize.HCLLocalize;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import org.intellij.terraform.config.TfConstants;
import org.intellij.terraform.config.util.TfExecutor;
import org.intellij.terraform.config.util.TfExecutorUtilKt;
import org.intellij.terraform.install.TfToolType;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Collectors;

// the default "shift ctrl alt F" keyboard shortcut is not registered: keymaps are defined by the platform
@ActionImpl(id = "TfFmtFileAction")
public class TfFmtFileAction extends TfExternalToolsAction {

  public TfFmtFileAction() {
    super(HCLLocalize.actionTffmtfileactionText(), HCLLocalize.actionTffmtfileactionDescription(), null);
  }

  @Override
  protected void doInvoke(Project project, String title, VirtualFile... virtualFiles) {
    Application.get().invokeAndWait(() -> FileDocumentManager.getInstance().saveAllDocuments());

    if (virtualFiles.length == 0) return;

    String[] filePaths = Arrays.stream(virtualFiles).map(VirtualFile::getPath).toArray(String[]::new);
    TfToolType toolType = TfExecutorUtilKt.getApplicableToolType(virtualFiles[0]);
    String[] parameters = new String[filePaths.length + 1];
    parameters[0] = "fmt";
    System.arraycopy(filePaths, 0, parameters, 1, filePaths.length);
    boolean success = TfExecutorUtilKt.executeSuspendable(
      TfExecutor.in(project, toolType)
        .withPresentableName(title)
        .withParameters(parameters)
        .showOutputOnError()
    );
    VirtualFileUtil.markDirtyAndRefresh(true, true, true, virtualFiles);
    // TfExecutor reports the failure itself, because of showOutputOnError.
    if (!success) return;
    NotificationService.getInstance()
      .newOfType(TfConstants.getNotificationGroup(), NotificationType.INFORMATION)
      .title(LocalizeValue.of(title))
      .content(HCLLocalize.notificationActionTffmtfileactionFinished(
        toolType.getExecutableName(),
        Arrays.stream(filePaths).map(it -> String.valueOf(Path.of(it).getFileName())).collect(Collectors.joining(" "))))
      .notify(project);
  }
}
