// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.codeinsight;

import consulo.codeEditor.Editor;
import consulo.language.editor.inspection.LocalQuickFixAndIntentionActionOnPsiElement;
import consulo.language.editor.intention.preview.IntentionPreviewUtils;
import consulo.language.editor.refactoring.localize.RefactoringLocalize;
import consulo.language.editor.refactoring.util.CommonRefactoringUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiNamedElement;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.psi.TfElementGenerator;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hil.refactoring.ILIntroduceVariableHandler;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public class AddVariableFix extends LocalQuickFixAndIntentionActionOnPsiElement {
  private final String vName;

  public AddVariableFix(PsiNamedElement element) {
    this(element, Objects.requireNonNull(element.getName()));
  }

  public AddVariableFix(PsiNamedElement element, String vName) {
    super(element);
    this.vName = vName;
  }

  public LocalizeValue getFamilyName() {
    return HCLLocalize.addvariablefixFamilyName();
  }

  @Override
  public LocalizeValue getText() {
    return HCLLocalize.addvariablefixText(vName);
  }

  @Override
  public void invoke(Project project, PsiFile psiFile, @Nullable Editor editor, PsiElement startElement, PsiElement endElement) {
    HCLBlock declaration = new TfElementGenerator(project).createVariable(vName, null, "\"\"");
    PsiElement anchor = ILIntroduceVariableHandler.findAnchor(List.of(startElement, endElement));
    if (anchor == null) {
      if (IntentionPreviewUtils.isIntentionPreviewActive()) {
        return;
      }
      CommonRefactoringUtil.showErrorHint(
        project,
        editor,
        RefactoringLocalize.cannotPerformRefactoringWithReason(HCLLocalize.refactoringIntroduceAnchorError()),
        HCLLocalize.refactoringIntroduceError(),
        null);
      return;
    }
    Objects.requireNonNull(anchor.getParent()).addBefore(declaration, anchor);
  }
}
