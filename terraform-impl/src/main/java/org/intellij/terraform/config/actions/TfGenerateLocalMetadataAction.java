// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.annotation.component.ActionImpl;
import consulo.dataContext.DataContext;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.project.ui.notification.Notification;
import consulo.project.ui.notification.NotificationAction;
import consulo.project.ui.notification.NotificationService;
import consulo.project.ui.notification.NotificationType;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.action.ActionManager;
import consulo.ui.ex.action.AnAction;
import consulo.ui.ex.action.AnActionEvent;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.config.TfConstants;
import org.intellij.terraform.config.model.local.TfLocalSchemaService;
import org.jspecify.annotations.Nullable;

import java.util.Set;

@ActionImpl(id = "TfGenerateLocalMetadataAction")
public class TfGenerateLocalMetadataAction extends TfExternalToolsAction {

  public TfGenerateLocalMetadataAction() {
    super(HCLLocalize.actionTfgeneratelocalmetadataactionText(), HCLLocalize.actionTfgeneratelocalmetadataactionDescription(), null);
  }

  @Override
  protected void doInvoke(Project project, String title, VirtualFile... virtualFiles) {
    TfLocalSchemaService tfLocalSchemaService = project.getInstance(TfLocalSchemaService.class);
    VirtualFile anyFileInModuleDir = virtualFiles.length > 0 ? virtualFiles[0] : null;
    VirtualFile lockFile = anyFileInModuleDir != null ? tfLocalSchemaService.findLockFile(anyFileInModuleDir) : null;
    VirtualFile moduleDir = anyFileInModuleDir != null
                            ? (anyFileInModuleDir.isDirectory() ? anyFileInModuleDir : anyFileInModuleDir.getParent())
                            : null;
    String moduleDirName = moduleDir != null ? moduleDir.getName() : null;
    if (lockFile == null) {
      NotificationService.getInstance()
        .newOfType(TfConstants.getNotificationGroup(), NotificationType.WARNING)
        .title(HCLLocalize.notificationTitleCantGenerateModel())
        .content(HCLLocalize.notificationContentThereNoTerraformLockHclFoundPleaseRunTerraformInit(String.valueOf(moduleDirName)))
        .addAction(new InitFolderAction(moduleDir))
        .notify(project);
      return;
    }
    tfLocalSchemaService.clearLocalModel(lockFile);
    tfLocalSchemaService.scheduleModelRebuild(Set.of(lockFile), true).getValue();
    NotificationService.getInstance()
      .newOfType(TfConstants.getNotificationGroup(), NotificationType.INFORMATION)
      .title(LocalizeValue.of(title))
      .content(HCLLocalize.notificationContentLocalModelHasBeenGeneratedSuccessfully(String.valueOf(moduleDirName)))
      .notify(project);
  }

  private static class InitFolderAction extends NotificationAction {
    private final @Nullable VirtualFile file;

    InitFolderAction(@Nullable VirtualFile file) {
      super(HCLLocalize.actionTfinitrequiredactionText());
      this.file = file;
    }

    @Override
    @RequiredUIAccess
    public void actionPerformed(AnActionEvent e, Notification notification) {
      notification.expire();
      if (file == null) return;
      AnAction tfInitAction = ActionManager.getInstance().getAction("TfInitRequiredAction");
      if (tfInitAction == null) return;
      DataContext dataContext = DataContext.builder()
        .add(VirtualFile.KEY, file)
        .add(Project.KEY, e.getData(Project.KEY))
        .build();
      tfInitAction.actionPerformed(AnActionEvent.createFromDataContext(e.getPlace(), null, dataContext));
    }
  }

}
