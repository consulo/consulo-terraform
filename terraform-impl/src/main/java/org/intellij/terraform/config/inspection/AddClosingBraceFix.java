// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.codeEditor.Editor;
import consulo.language.editor.inspection.LocalQuickFixAndIntentionActionOnPsiElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.jspecify.annotations.Nullable;
import java.util.Objects;

public class AddClosingBraceFix extends LocalQuickFixAndIntentionActionOnPsiElement {
  public AddClosingBraceFix(PsiElement before) {
    super(before);
  }

  @Override
  public LocalizeValue getText() {
    return HCLLocalize.unknownBlockTypeInspectionAddClosingBraceQuickFixTest();
  }

  @Override
  @RequiredReadAction
  public void invoke(Project project, PsiFile file, @Nullable Editor editor, PsiElement element, PsiElement endElement) {
    Objects.requireNonNull(element.getContainingFile()).getFileDocument().insertString(element.getNode().getStartOffset(), "}\n");
  }
}
