// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.inspection;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.progress.ProgressIndicatorProvider;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLPsiUtilKt;
import org.intellij.terraform.hil.HILLanguage;
import org.intellij.terraform.hil.psi.ILElementVisitor;
import org.intellij.terraform.hil.psi.ILSelectExpression;
import org.intellij.terraform.hil.psi.ILVariable;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class HILMissingSelfInContextInspection extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    PsiFile topLevelFile = InjectedLanguageManager.getInstance(file.getProject()).getTopLevelFile(file);
    return UtilKt.isTfOrTofuPsiFile(topLevelFile);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return new MyEV(holder);
  }

  @Override
  public @Nullable Language getLanguage() {
    return HILLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "HILMissingSelfInContext";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.hilScopeNotAvailableInContextInspectionDisplayName();
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HCLLocalize.terraformFilesInspectionGroupDisplayName();
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.ERROR;
  }

  public static class MyEV extends ILElementVisitor {
    private final ProblemsHolder holder;

    public MyEV(ProblemsHolder holder) {
      this.holder = holder;
    }

    public ProblemsHolder getHolder() {
      return holder;
    }

    @Override
    public void visitILVariable(ILVariable element) {
      ProgressIndicatorProvider.checkCanceled();
      if (!Constants.HCL_SELF_IDENTIFIER.equals(element.getName())) return;

      HCLElement host = ILExpressionBaseKt.getHCLHost(element);
      if (host == null) return;
      if (!(element.getParent() instanceof ILSelectExpression parent)) return;
      if (parent.getFrom() != element) return;

      if (HCLPsiUtilKt.getProvisionerOfResource(host) != null) return;
      if (HCLPsiUtilKt.getConnectionOfResource(host) != null) return;

      holder.newProblem(HCLLocalize.hilScopeNotAvailableInContextInspectionIllegalSelfUseMessage())
        .range(element)
        .highlightType(ProblemHighlightType.GENERIC_ERROR)
        .create();
    }
  }

}
