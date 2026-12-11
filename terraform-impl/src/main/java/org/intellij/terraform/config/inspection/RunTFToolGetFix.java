// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.logging.Logger;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.ex.awt.Messages;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.config.util.TfExecutor;
import org.intellij.terraform.config.util.TfExecutorService;
import org.intellij.terraform.config.util.TfExecutorUtilKt;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.install.TfToolType;

public class RunTFToolGetFix implements LocalQuickFix {
  private static final Logger LOG = Logger.getInstance(RunTFToolGetFix.class);

  private final String directoryName;
  private final String executableName;

  public RunTFToolGetFix(String directoryName, String executableName) {
    this.directoryName = directoryName;
    this.executableName = executableName;
  }

  @Override
  public LocalizeValue getName() {
    return HCLLocalize.missingModuleInspectionRunTerraformGetQuickFixName(directoryName, executableName);
  }

  @Override
  public boolean startInWriteAction() {
    return false;
  }

  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    PsiElement element = descriptor.getPsiElement();
    if (!(element instanceof HCLBlock block)) return;
    PsiFile file = block.getContainingFile();
    PsiDirectory dir = file != null ? file.getContainingDirectory() : null;
    if (dir == null) return;

    VirtualFile vf = dir.getVirtualFile();
    if (!vf.isInLocalFileSystem()) {
      LOG.warn("Cannot run on non-local FS: " + vf);
      return;
    }
    TfToolType toolType = TfExecutorUtilKt.getApplicableToolType(vf);
    try {
      project.getInstance(TfExecutorService.class).executeInBackground(
        TfExecutor.in(project, toolType)
          .withWorkDirectory(vf.getPath())
          .withParameters("get")
          .withPresentableName(toolType.getExecutableName() + " get")
          .showOutputOnError()
          .showNotifications(true, false)
      );
    }
    catch (Exception e) {
      LOG.warn("Failed to run '" + toolType.getExecutableName() + " get': " + e.getMessage(), e);
      Messages.showMessageDialog(project,
                                 HCLLocalize.missingModuleInspectionRunTerraformGetQuickFixFailureMessage(String.valueOf(e.getMessage()),
                                                                                                          toolType.getExecutableName()).get(),
                                 HCLLocalize.missingModuleInspectionRunTerraformGetQuickFixFailureTitle(toolType.getDisplayName()).get(),
                                 Messages.getErrorIcon());
    }
  }
}
