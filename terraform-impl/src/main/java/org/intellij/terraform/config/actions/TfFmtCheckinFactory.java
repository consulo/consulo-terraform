// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.Application;
import consulo.application.ReadAction;
import consulo.application.dumb.DumbAware;
import consulo.application.progress.ProgressIndicator;
import consulo.component.ProcessCanceledException;
import consulo.document.FileDocumentManager;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.versionControlSystem.change.CommitContext;
import consulo.versionControlSystem.checkin.CheckinHandler;
import consulo.versionControlSystem.checkin.CheckinHandlerFactory;
import consulo.versionControlSystem.checkin.CheckinProjectPanel;
import consulo.versionControlSystem.checkin.CommitCheck;
import consulo.versionControlSystem.checkin.CommitInfo;
import consulo.versionControlSystem.checkin.CommitProblem;
import consulo.versionControlSystem.ui.CheckBoxRefreshableOnComponent;
import consulo.versionControlSystem.ui.RefreshableOnComponent;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.runtime.TfProjectSettings;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@ExtensionImpl(order = "last")
public class TfFmtCheckinFactory extends CheckinHandlerFactory {
  @Override
  public CheckinHandler createHandler(CheckinProjectPanel panel, CommitContext commitContext) {
    return new TFFmtCommitCheck(panel.getProject());
  }

  private static class TFFmtCommitCheck extends CheckinHandler implements CommitCheck, DumbAware {
    private final Project project;

    TFFmtCommitCheck(Project project) {
      this.project = project;
    }

    @Override
    public ExecutionOrder getExecutionOrder() {
      return ExecutionOrder.MODIFICATION;
    }

    @Override
    public boolean isDumbAware() {
      return true;
    }

    @Override
    public boolean isEnabled() {
      return TfProjectSettings.getInstance(project).isFormattedBeforeCommit();
    }

    @Override
    public @Nullable CommitProblem runCheck(CommitInfo commitInfo, ProgressIndicator indicator) {
      Application.get().invokeAndWait(() -> FileDocumentManager.getInstance().saveAllDocuments());

      PsiManager manager = PsiManager.getInstance(project);
      List<PsiFile> commitedPsiFiles = ReadAction.compute(() -> {
        List<PsiFile> result = new ArrayList<>();
        for (VirtualFile it : commitInfo.getCommittedVirtualFiles()) {
          if (!UtilKt.isTfOrTofuExtension(it.getExtension())) continue;
          PsiFile psiFile = manager.findFile(it);
          if (psiFile instanceof HCLFile) {
            result.add(psiFile);
          }
        }
        return result;
      });

      try {
        VirtualFile[] virtualFiles = commitedPsiFiles.stream().map(PsiFile::getVirtualFile).toArray(VirtualFile[]::new);
        new TfFmtFileAction().invoke(project, Constants.TF_FMT, virtualFiles);
      }
      catch (ProcessCanceledException e) {
        throw e;
      }
      catch (Exception e) {
        return new TfFmtCommitProblem();
      }
      return null;
    }

    @Override
    public RefreshableOnComponent getBeforeCheckinConfigurationPanel() {
      TfProjectSettings settings = TfProjectSettings.getInstance(project);
      return new CheckBoxRefreshableOnComponent(LocalizeValue.of(Constants.TF_FMT),
                                                settings::isFormattedBeforeCommit,
                                                settings::setFormattedBeforeCommit);
    }
  }

  private static class TfFmtCommitProblem implements CommitProblem {
    @Override
    public LocalizeValue getText() {
      return HCLLocalize.terraformFmtCommitErrorMessage();
    }
  }
}
