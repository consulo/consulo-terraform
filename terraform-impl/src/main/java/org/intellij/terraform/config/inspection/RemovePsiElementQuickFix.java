// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.codeEditor.Editor;
import consulo.language.editor.inspection.LocalQuickFixAndIntentionActionOnPsiElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.jspecify.annotations.Nullable;

public abstract class RemovePsiElementQuickFix extends LocalQuickFixAndIntentionActionOnPsiElement {
  protected RemovePsiElementQuickFix(HCLElement element) {
    super(element);
  }

  @Override
  public void invoke(Project project, PsiFile file, @Nullable Editor editor, PsiElement startElement, PsiElement endElement) {
    if (startElement instanceof HCLElement element) {
      element.delete();
    }
  }
}
