// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.codeinsight;

import consulo.codeEditor.Editor;
import consulo.language.editor.inspection.LocalQuickFixAndIntentionActionOnPsiElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.hcl.psi.HCLElementGenerator;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.jspecify.annotations.Nullable;

public class UnwrapHCLStringQuickFix extends LocalQuickFixAndIntentionActionOnPsiElement {
  public UnwrapHCLStringQuickFix(HCLStringLiteral element) {
    super(element);
  }

  @Override
  public LocalizeValue getText() {
    return HCLLocalize.hilLiteralAnnotatorUnwrapStringQuickFixText();
  }

  @Override
  public void invoke(Project project, PsiFile file, @Nullable Editor editor, PsiElement startElement, PsiElement endElement) {
    if (!(startElement instanceof HCLStringLiteral element)) return;
    HCLExpression key;
    try {
      key = new HCLElementGenerator(project).createPropertyKey(element.getValue());
    }
    catch (IllegalStateException e) {
      return;
    }
    element.replace(key);
  }
}
