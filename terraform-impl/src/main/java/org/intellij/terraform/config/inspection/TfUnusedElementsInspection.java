// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.progress.ProgressIndicatorProvider;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.search.PsiSearchHelper;
import consulo.language.psi.search.ReferencesSearch;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.model.ModuleKt;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class TfUnusedElementsInspection extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return UtilKt.isTfOrTofuPsiFile(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return new TfVisitor(holder);
  }

  public class TfVisitor extends HCLElementVisitor {
    private final ProblemsHolder holder;

    public TfVisitor(ProblemsHolder holder) {
      this.holder = holder;
    }

    @Override
    @RequiredReadAction
    public void visitBlock(HCLBlock block) {
      checkElement(holder, block);
    }

    @Override
    @RequiredReadAction
    public void visitProperty(HCLProperty property) {
      checkElement(holder, property);
    }
  }

  @RequiredReadAction
  private static void checkElement(ProblemsHolder holder, HCLElement element) {
    ProgressIndicatorProvider.checkCanceled();
    String name = org.intellij.terraform.hcl.psi.UtilKt.getReferenceName(element);
    if (name == null) return;
    // Need to know is that a suitable hclElement before reference search (isElementUnused method)
    HclUnusedElement unused = getHclUnusedElement(element, name);
    if (unused == null) return;

    if (isElementUnused(element, name)) {
      PsiElement highlighted = HCLPsiUtil.getIdentifierPsi(element);
      if (highlighted == null) return;
      holder.newProblem(unused.inspectionMessage())
        .range(highlighted)
        .highlightType(ProblemHighlightType.LIKE_UNUSED_SYMBOL)
        .withFix(unused.quickFix())
        .create();
    }
  }

  @RequiredReadAction
  private static boolean isElementUnused(HCLElement element, String name) {
    ProgressIndicatorProvider.checkCanceled();
    Project project = element.getProject();
    GlobalSearchScope searchScope = ModuleKt.restrictToTerraformFiles(GlobalSearchScope.projectScope(project), project);

    PsiSearchHelper.SearchCostResult costSearch =
      PsiSearchHelper.getInstance(project).isCheapEnoughToSearch(name, searchScope, element.getContainingFile(), null);
    if (costSearch == PsiSearchHelper.SearchCostResult.TOO_MANY_OCCURRENCES) {
      return false;
    }

    return ReferencesSearch.search(element, searchScope, false).findFirst() == null;
  }

  private static @Nullable HclUnusedElement getHclUnusedElement(HCLElement element, String name) {
    if (TfPsiPatterns.LocalProperty.accepts(element)) {
      return new HclUnusedElement(HCLLocalize.unusedLocalInspectionErrorMessage(name), new RemoveLocalQuickFix(element));
    }
    if (TfPsiPatterns.VariableRootBlock.accepts(element)) {
      return new HclUnusedElement(HCLLocalize.unusedVariableInspectionErrorMessage(name), new RemoveVariableQuickFix(element));
    }
    if (TfPsiPatterns.DataSourceRootBlock.accepts(element)) {
      return new HclUnusedElement(HCLLocalize.unusedDataSourceInspectionErrorMessage(name), new RemoveDataSourceQuickFix(element));
    }
    return null;
  }

  private record HclUnusedElement(LocalizeValue inspectionMessage, LocalQuickFix quickFix) {
  }

  private static final class RemoveVariableQuickFix extends RemovePsiElementQuickFix {
    RemoveVariableQuickFix(HCLElement element) {
      super(element);
    }

    @Override
    public LocalizeValue getText() {
      return HCLLocalize.unusedVariableInspectionQuickFixName();
    }
  }

  private static final class RemoveLocalQuickFix extends RemovePsiElementQuickFix {
    RemoveLocalQuickFix(HCLElement element) {
      super(element);
    }

    @Override
    public LocalizeValue getText() {
      return HCLLocalize.unusedLocalInspectionQuickFixName();
    }
  }

  private static final class RemoveDataSourceQuickFix extends RemovePsiElementQuickFix {
    RemoveDataSourceQuickFix(HCLElement element) {
      super(element);
    }

    @Override
    public LocalizeValue getText() {
      return HCLLocalize.unusedDataSourceInspectionQuickFixName();
    }
  }

  @Override
  public String getShortName() {
    return "TfUnusedElements";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.unusedLocalInspectionDisplayName();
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

  @Override
  public @Nullable Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
