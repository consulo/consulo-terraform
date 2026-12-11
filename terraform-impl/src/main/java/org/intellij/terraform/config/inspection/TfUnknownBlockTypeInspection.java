// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.progress.ProgressIndicatorProvider;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.actions.TfInitActionKt;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.jspecify.annotations.Nullable;

import java.util.Map;

@ExtensionImpl
public class TfUnknownBlockTypeInspection extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return org.intellij.terraform.UtilKt.isTfOrTofuPsiFile(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return new TfBlockVisitor(holder);
  }

  public class TfBlockVisitor extends HCLElementVisitor {
    private final ProblemsHolder holder;

    public TfBlockVisitor(ProblemsHolder holder) {
      this.holder = holder;
    }

    public ProblemsHolder getHolder() {
      return holder;
    }

    @Override
    @RequiredReadAction
    public void visitBlock(HCLBlock block) {
      ProgressIndicatorProvider.checkCanceled();
      String type = UtilKt.getNameElementUnquoted(block, 0);
      if (type != null && !type.isEmpty()) {
        doCheck(block, holder, type);
      }
    }
  }

  @RequiredReadAction
  private static void doCheck(HCLBlock block, ProblemsHolder holder, String type) {
    // It could be a root block or block inside Object
    // Object could be the value of some property or right part of another object
    PsiElement parent = PsiTreeUtil.getParentOfType(block, HCLBlock.class, HCLFile.class);
    if (parent == null) return;
    boolean isRootBlock = TfTypeModel.findRootBlock(type, block) != null;
    if (parent instanceof HCLFile) {
      if (isRootBlock) {
        return;
      }

      registerUnknownBlockProblem(block, holder, type);
    }
    else if (parent instanceof HCLBlock parentBlock) {
      if (UtilKt.getNameElementUnquoted(parentBlock, 0) == null) return;
      if (parentBlock.getObject() == null) return;
      if (TfPsiPatterns.DynamicBlock.accepts(block) || TfPsiPatterns.DynamicBlockContent.accepts(block)) {
        return;
      }

      Map<String, PropertyOrBlockType> properties = TfModelHelper.getBlockProperties(parentBlock);
      if (properties.get(type) instanceof BlockType) return;

      // Check for non-closed root block (issue #93)
      if (TfPsiPatterns.RootBlock.accepts(parentBlock) && isRootBlock) {
        holder.newProblem(HCLLocalize.unknownBlockTypeInspectionMissingClosingBraceErrorMessage())
          .range(block.getNameElements()[0])
          .highlightType(ProblemHighlightType.GENERIC_ERROR)
          .withFix(new AddClosingBraceFix(block.getNameElements()[0]))
          .create();
        return;
      }
      registerUnknownBlockProblem(block, holder, type);
    }
  }

  @RequiredReadAction
  private static void registerUnknownBlockProblem(HCLBlock block, ProblemsHolder holder, String type) {
    holder.newProblem(HCLLocalize.unknownBlockTypeInspectionUnknownBlockTypeErrorMessage(type))
      .range(block.getNameElements()[0])
      .withOptionalFix(TfInitActionKt.createQuickFixNotInitialized(block))
      .withFix(new RemoveBlockQuickFix(block))
      .create();
  }

  @Override
  public String getShortName() {
    return "TfUnknownBlockType";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.unknownBlockTypeInspectionDisplayName();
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
