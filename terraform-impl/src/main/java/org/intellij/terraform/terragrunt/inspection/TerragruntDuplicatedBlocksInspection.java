// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.terragrunt.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.inspection.DeleteBlockQuickFix;
import org.intellij.terraform.config.inspection.RenameBlockQuickFix;
import org.intellij.terraform.config.inspection.TfDuplicatedInspectionBase;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.terragrunt.TerragruntConstantsKt;
import org.intellij.terraform.terragrunt.codeinsight.TerragruntUnitHelper;
import org.intellij.terraform.terragrunt.patterns.TerragruntPsiPatterns;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@ExtensionImpl
public class TerragruntDuplicatedBlocksInspection extends TfDuplicatedInspectionBase {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return org.intellij.terraform.terragrunt.UtilKt.isTerragruntPsiFile(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    PsiFile file = holder.getFile();
    if (!TerragruntPsiPatterns.TerragruntFile.accepts(file)) {
      return PsiElementVisitor.EMPTY_VISITOR;
    }

    return createVisitor(holder);
  }

  @Override
  public PsiElementVisitor createVisitor(ProblemsHolder holder) {
    return new RootBlocksVisitor(holder);
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "TerragruntDuplicatedBlocks";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.terragruntDuplicatedBlocksInspectionDisplayName();
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HCLLocalize.terragruntFilesInspectionGroupDisplayName();
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.WARNING;
  }

  public class RootBlocksVisitor extends HCLElementVisitor {
    private final ProblemsHolder holder;

    public RootBlocksVisitor(ProblemsHolder holder) {
      this.holder = holder;
    }

    public ProblemsHolder getHolder() {
      return holder;
    }

    @Override
    @RequiredReadAction
    public void visitBlock(HCLBlock block) {
      if (!(block.getParent() instanceof PsiFile)) return;

      String name = UtilKt.getNameElementUnquoted(block, 1);
      if (name == null) return;
      List<HCLBlock> duplicates = getDuplicates(block, name);
      if (duplicates == null) return;

      List<LocalQuickFix> fixes = new ArrayList<>();
      fixes.add(new RenameBlockQuickFix());
      fixes.add(new DeleteBlockQuickFix());
      fixes.addAll(List.of(getDefaultFixes(block, new ArrayList<HCLElement>(duplicates))));

      holder.newProblem(HCLLocalize.terragruntDuplicatedBlocksInspectionErrorMessage(name))
        .range(block)
        .highlightType(ProblemHighlightType.WARNING)
        .withFixes(fixes.toArray(LocalQuickFix.EMPTY_ARRAY))
        .create();
    }
  }

  private @Nullable List<HCLBlock> getDuplicates(HCLBlock block, String name) {
    String blockType;
    if (TerragruntPsiPatterns.StackBlockPattern.accepts(block)) {
      blockType = Constants.HCL_STACK_IDENTIFIER;
    }
    else if (TerragruntPsiPatterns.UnitBlockPattern.accepts(block)) {
      blockType = TerragruntConstantsKt.TERRAGRUNT_UNIT;
    }
    else if (TerragruntPsiPatterns.IncludeBlockPattern.accepts(block)) {
      blockType = TerragruntConstantsKt.TERRAGRUNT_INCLUDE;
    }
    else if (TerragruntPsiPatterns.DependencyBlockPattern.accepts(block)) {
      blockType = TerragruntConstantsKt.TERRAGRUNT_DEPENDENCY;
    }
    else if (TerragruntPsiPatterns.GenerateBlockPattern.accepts(block)) {
      blockType = TerragruntConstantsKt.TERRAGRUNT_GENERATE;
    }
    else if (TerragruntPsiPatterns.FeatureBlockPattern.accepts(block)) {
      blockType = TerragruntConstantsKt.TERRAGRUNT_FEATURE;
    }
    else {
      return null;
    }

    List<HCLBlock> matchedBlocks = TerragruntUnitHelper.collectMatchingBlocks(block, blockType, name);
    if (matchedBlocks.isEmpty()) return null;
    if (matchedBlocks.size() == 1 && matchedBlocks.get(0) == block) {
      return null;
    }

    return matchedBlocks;
  }
}
