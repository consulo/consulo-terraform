// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.application.Application;
import consulo.application.progress.ProgressIndicator;
import consulo.application.progress.Task;
import consulo.component.ProcessCanceledException;
import consulo.document.FileDocumentManager;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.project.ui.notification.NotificationService;
import consulo.project.ui.notification.NotificationType;
import consulo.terraform.localize.HCLLocalize;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.VirtualFileManager;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.intellij.terraform.config.TfConstants;
import org.intellij.terraform.config.model.local.TfLocalSchemaService;
import org.intellij.terraform.config.util.TfExecutor;
import org.intellij.terraform.config.util.TfExecutorUtilKt;
import org.intellij.terraform.install.TfToolType;
import org.intellij.terraform.runtime.TfToolPathDetector;
import org.intellij.terraform.runtime.TfToolPathDetectorKt;

import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.Objects;

@Singleton
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
public class TfActionService {
  private final Project project;

  @Inject
  public TfActionService(Project project) {
    this.project = project;
  }

  public CompletableFuture<Void> scheduleTerraformInit(String directory, boolean notifyOnSuccess) {
    LocalizeValue title = HCLLocalize.progressTitleTerraformInit();
    VirtualFile dirFile = VirtualFileManager.getInstance().findFileByNioPath(Path.of(directory));
    if (dirFile == null || !dirFile.isDirectory()) {
      NotificationService.getInstance()
        .newOfType(TfConstants.getNotificationGroup(), NotificationType.ERROR)
        .title(title)
        .content(HCLLocalize.notificationContentCannotFindDirectory(directory))
        .notify(project);
      return CompletableFuture.completedFuture(null);
    }
    return scheduleTerraformInit(dirFile, notifyOnSuccess);
  }

  public CompletableFuture<Void> scheduleTerraformInit(VirtualFile dirFile, boolean notifyOnSuccess) {
    CompletableFuture<Void> result = new CompletableFuture<>();
    new Task.Backgroundable(project, HCLLocalize.progressTitleTerraformInit()) {
      @Override
      public void run(ProgressIndicator indicator) {
        initTerraform(dirFile, notifyOnSuccess);
      }

      @Override
      public void onFinished() {
        result.complete(null);
      }
    }.queue();
    return result;
  }

  /**
   * Must be called from a background thread (with a progress indicator).
   */
  public void initTerraform(VirtualFile dirFile, boolean notifyOnSuccess) {
    String title = HCLLocalize.progressTitleTerraformInit().get();
    TfToolType toolType = TfExecutorUtilKt.getApplicableToolType(dirFile);

    if (!TfToolPathDetector.getInstance(project).detectAndVerifyTool(toolType, false)) {
      TfToolPathDetectorKt.showIncorrectPathNotification(project, toolType);
      return;
    }
    if (!execTerraformInit(dirFile, project, title)) {
      NotificationService.getInstance()
        .newOfType(TfConstants.getNotificationGroup(), NotificationType.WARNING)
        .title(LocalizeValue.of(title))
        .content(HCLLocalize.notificationContentTerraformInitFailed(toolType.getExecutableName(), dirFile.getName()))
        .notify(project);
      return;
    }
    try {
      TfLocalSchemaService tfLocalSchemaService = project.getInstance(TfLocalSchemaService.class);
      tfLocalSchemaService.scheduleModelRebuild(Set.of(dirFile), true).getValueAsync().whenComplete((models, e) -> {
        Throwable cause = e instanceof CompletionException && e.getCause() != null ? e.getCause() : e;
        if (cause != null && !(cause instanceof CancellationException) && !(cause instanceof ProcessCanceledException)) {
          TfExternalToolsActionKt.notifyError(title, project, cause);
        }
      });
      if (notifyOnSuccess) {
        tfLocalSchemaService.awaitModelsReady();
        NotificationService.getInstance()
          .newOfType(TfConstants.getNotificationGroup(), NotificationType.INFORMATION)
          .title(LocalizeValue.of(title))
          .content(HCLLocalize.notificationContentTerraformInitSucceed(toolType.getExecutableName(), dirFile.getName()))
          .notify(project);
      }
    }
    catch (ProcessCanceledException | CancellationException e) {
      throw e;
    }
    catch (Exception e) {
      TfExternalToolsActionKt.notifyError(title, project, e);
    }
  }

  private static boolean execTerraformInit(VirtualFile virtualFile, Project project, String title) {
    Application.get().invokeAndWait(() -> FileDocumentManager.getInstance().saveAllDocuments());
    VirtualFile directory = virtualFile.isDirectory() ? virtualFile : Objects.requireNonNull(virtualFile.getParent());
    boolean success = TfExecutorUtilKt.executeSuspendable(
      TfExecutor.in(project, TfExecutorUtilKt.getApplicableToolType(directory))
        .withPresentableName(title)
        .withParameters("init")
        .showOutputOnError()
        .withWorkDirectory(directory.getCanonicalPath())
    );
    VirtualFileUtil.markDirtyAndRefresh(false, true, true, directory);
    return success;
  }

}
