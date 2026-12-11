// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.progress.ProgressIndicatorProvider;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.inspection.SuppressQuickFix;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.actions.TfInitActionKt;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.ModuleDetectionUtil;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.config.util.TfExecutorUtilKt;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.install.TfToolType;
import org.jspecify.annotations.Nullable;
import java.util.Objects;

@ExtensionImpl
public class TfMissingModuleInspection extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return org.intellij.terraform.UtilKt.isTfOrTofuPsiFile(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return new MyEV(holder);
  }

  @Override
  public String getID() {
    return "MissingModule";
  }

  @Override
  public SuppressQuickFix[] getBatchSuppressActions(@Nullable PsiElement element) {
    return super.getBatchSuppressActions(PsiTreeUtil.getParentOfType(element, HCLBlock.class, false));
  }

  public class MyEV extends HCLElementVisitor {
    private final ProblemsHolder holder;

    public MyEV(ProblemsHolder holder) {
      this.holder = holder;
    }

    public ProblemsHolder getHolder() {
      return holder;
    }

    @Override
    @RequiredReadAction
    public void visitBlock(HCLBlock block) {
      ProgressIndicatorProvider.checkCanceled();
      if (UtilKt.getNameElementUnquoted(block, 0) == null) return;
      if (block.getObject() == null) return;
      if (!TfPsiPatterns.ModuleRootBlock.accepts(block)) return;
      if (TfPsiPatterns.ModuleWithEmptySource.accepts(block)) return;
      doCheck(holder, block);
    }
  }

  @RequiredReadAction
  private static void doCheck(ProblemsHolder holder, HCLBlock block) {
    PsiDirectory directory = Objects.requireNonNull(block.getContainingFile()).getContainingDirectory();
    if (directory == null) return;

    ModuleDetectionUtil.Result<Module> pair = ModuleDetectionUtil.getAsModuleBlockOrError(block);
    if (!(pair instanceof ModuleDetectionUtil.Result.Failure<Module> failure)) return;
    String err = failure.getFailureString();

    ProgressIndicatorProvider.checkCanceled();

    TfToolType applicableToolType = TfExecutorUtilKt.getApplicableToolType(directory.getVirtualFile());

    holder.newProblem(HCLLocalize.missingModuleInspectionMissingModuleErrorMessage(err))
      .range(block)
      .highlightType(ProblemHighlightType.GENERIC_ERROR_OR_WARNING)
      .withFix(new RunTFToolGetFix(directory.getName(), applicableToolType.getExecutableName()))
      .withOptionalFix(TfInitActionKt.createQuickFixNotInitialized(block))
      .create();
  }

  @Override
  public String getShortName() {
    return "TfMissingModule";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.missingModuleInspectionDisplayName();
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
