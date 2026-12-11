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
import consulo.language.pattern.PlatformPatterns;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiReference;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.actions.TfInitActionKt;
import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hil.HILLanguage;
import org.intellij.terraform.hil.psi.DynamicBlockVariableReferenceProvider;
import org.intellij.terraform.hil.psi.ForVariableDirectReference;
import org.intellij.terraform.hil.psi.ILElementVisitor;
import org.intellij.terraform.hil.psi.ILSelectExpression;
import org.intellij.terraform.hil.psi.ILVariable;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class HILUnknownResourceTypeInspection extends LocalInspectionTool {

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
    return "HILUnknownResourceType";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.hilUnknownResourceTypeInspectionDisplayName();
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
    return HighlightDisplayLevel.WARNING;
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
    @SuppressWarnings("unchecked")
    public void visitILVariable(ILVariable element) {
      ProgressIndicatorProvider.checkCanceled();
      HCLElement host = ILExpressionBaseKt.getHCLHost(element);
      if (host == null) return;
      if (!(element.getParent() instanceof ILSelectExpression parent)) return;
      if (parent.getFrom() != element) return;

      String name = element.getName();
      if (name == null) return;

      if (TfCompletionUtil.Scopes.contains(name)) return;
      if (HILUnknownResourceTypeInspectionKt.isExistingResourceType(element, host)) return;

      if (DynamicBlockVariableReferenceProvider.INSTANCE.getDynamicWithIteratorName(host, name) != null) return;
      if (name.equals("each") &&
          PlatformPatterns.psiElement().inside(
            true,
            PlatformPatterns.or(TfPsiPatterns.ResourceRootBlock,
                                TfPsiPatterns.DataSourceRootBlock,
                                TfPsiPatterns.ModuleRootBlock)
          ).accepts(host)) {
        return;
      }

      for (PsiReference reference : element.getReferences()) {
        if (reference instanceof ForVariableDirectReference && reference.resolve() != null) return;
      }

      holder.newProblem(HCLLocalize.hilUnknownResourceTypeInspectionUnknownResourceTypeErrorMessage())
        .range(element)
        .highlightType(ProblemHighlightType.GENERIC_ERROR_OR_WARNING)
        .withOptionalFix(TfInitActionKt.createQuickFixNotInitialized(element))
        .create();
    }
  }

}
