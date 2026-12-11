// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.actions.TfInitActionKt;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class TfNotInitializedInspection extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return UtilKt.isTfOrTofuPsiFile(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return new HCLElementVisitor() {
      @Override
      public void visitFile(PsiFile psiFile) {
        super.visitFile(psiFile);
        LocalQuickFix initializedFix = TfInitActionKt.createQuickFixNotInitialized(psiFile);
        if (initializedFix != null) {
          holder.newProblem(HCLLocalize.notInitializedInspectionErrorMessage())
            .range(psiFile)
            .highlightType(ProblemHighlightType.GENERIC_ERROR_OR_WARNING)
            .withFix(initializedFix)
            .create();
        }
      }
    };
  }

  @Override
  public String getID() {
    return "NotInitialized";
  }

  @Override
  public String getShortName() {
    return "TfNotInitialized";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.notInitializedInspectionDisplayName();
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HCLLocalize.terraformFilesInspectionGroupDisplayName();
  }

  @Override
  public boolean isEnabledByDefault() {
    return false;
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.WARNING;
  }

  @Override
  public @Nullable Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
