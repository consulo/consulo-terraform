// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.intention.LowPriorityAction;
import consulo.language.psi.PsiElement;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.hcl.psi.HCLBlock;

public class DeleteBlockQuickFix implements LocalQuickFix, LowPriorityAction {
  @Override
  public LocalizeValue getName() {
    return HCLLocalize.deleteHclBlockQuickFixName();
  }

  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    PsiElement element = descriptor.getPsiElement();
    if (element instanceof HCLBlock block) {
      block.delete();
    }
  }
}
