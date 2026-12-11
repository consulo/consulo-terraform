// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.codeEditor.Editor;
import consulo.language.editor.inspection.LocalQuickFixAndIntentionActionOnPsiElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.jspecify.annotations.Nullable;

public class RemoveBlockQuickFix extends LocalQuickFixAndIntentionActionOnPsiElement {
  public RemoveBlockQuickFix(HCLBlock element) {
    super(element);
  }

  @Override
  public LocalizeValue getText() {
    return HCLLocalize.unknownBlockTypeInspectionQuickFixName();
  }

  @Override
  public void invoke(Project project, PsiFile file, @Nullable Editor editor, PsiElement startElement, PsiElement endElement) {
    if (startElement instanceof HCLBlock block) {
      block.delete();
    }
  }
}
