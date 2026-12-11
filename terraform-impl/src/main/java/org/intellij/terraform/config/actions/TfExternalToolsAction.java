// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.ui.ex.action.AnActionWithSyncUpdate;
import consulo.application.progress.Task;
import consulo.component.ProcessCanceledException;
import consulo.localize.LocalizeValue;
import consulo.logging.Logger;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.ui.image.Image;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.config.util.TfExecutorUtilKt;
import org.intellij.terraform.install.TfToolType;
import org.intellij.terraform.runtime.TfToolPathDetector;
import org.intellij.terraform.runtime.TfToolPathDetectorKt;
import org.jspecify.annotations.Nullable;

public abstract class TfExternalToolsAction extends DumbAwareAction implements AnActionWithSyncUpdate {
  private static final Logger LOG = Logger.getInstance(TfExternalToolsAction.class);

  protected TfExternalToolsAction(LocalizeValue text, LocalizeValue description, @Nullable Image icon) {
    super(text, description, icon);
  }

  @Override
  public void update(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    VirtualFile file = e.getData(VirtualFile.KEY);
    e.getPresentation().setEnabledAndVisible(project != null &&
                                             file != null &&
                                             TfExternalToolsActionKt.isTfOrTofuAvailable(file));
  }

  @Override
  @RequiredUIAccess
  public void actionPerformed(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    if (project == null) return;
    VirtualFile file = e.getData(VirtualFile.KEY);
    if (file == null) return;
    LocalizeValue text = e.getPresentation().getTextValue();
    String title = text.get().isEmpty() ? HCLLocalize.progressTitleProcessing().get() : text.get();

    // the tool detection and the tool execution share one background task
    Task.Backgroundable.queue(project, LocalizeValue.of(title), indicator -> {
      try {
        TfToolType toolType = TfExecutorUtilKt.getApplicableToolType(file);
        boolean isToolConfigured = TfToolPathDetector.getInstance(project).detectAndVerifyTool(toolType, false);
        if (!isToolConfigured) {
          TfToolPathDetectorKt.showIncorrectPathNotification(project, toolType);
          return;
        }
        invoke(project, title, file);
      }
      catch (ProcessCanceledException ex) {
        throw ex;
      }
      catch (Exception ex) {
        TfExternalToolsActionKt.notifyError(title, project, ex);
        LOG.error(ex);
      }
    });
  }

  /**
   * Must be called from a background thread.
   */
  public void invoke(Project project, String title, VirtualFile... virtualFiles) {
    // Project trust is not tracked by the platform: every project is treated as trusted
    doInvoke(project, title, virtualFiles);
  }

  protected abstract void doInvoke(Project project, String title, VirtualFile... virtualFiles);
}
