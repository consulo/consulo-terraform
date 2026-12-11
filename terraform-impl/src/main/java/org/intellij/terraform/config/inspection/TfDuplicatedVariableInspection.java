// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiElementVisitor;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import consulo.util.collection.ArrayUtil;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@ExtensionImpl
public class TfDuplicatedVariableInspection extends TfDuplicatedInspectionBase {
  @Override
  public PsiElementVisitor createVisitor(ProblemsHolder holder) {
    return new VariableBlockVisitor(holder);
  }

  public class VariableBlockVisitor extends HCLElementVisitor {
    private final ProblemsHolder holder;

    public VariableBlockVisitor(ProblemsHolder holder) {
      this.holder = holder;
    }

    public ProblemsHolder getHolder() {
      return holder;
    }

    @Override
    @RequiredReadAction
    public void visitBlock(HCLBlock block) {
      List<HCLBlock> duplicates = getDuplicates(block);
      if (duplicates == null) return;
      String name = UtilKt.getNameElementUnquoted(block, 1);
      if (name == null) return;
      holder.newProblem(HCLLocalize.duplicatedVariableInspectionMultipleDeclarationErrorMessage(name))
        .range(block)
        .highlightType(ProblemHighlightType.GENERIC_ERROR)
        .withFixes(ArrayUtil.mergeArrays(new LocalQuickFix[]{new RenameBlockQuickFix(), new DeleteBlockQuickFix()},
                                         getDefaultFixes(block, duplicates)))
        .create();
    }
  }

  private static @Nullable List<HCLBlock> getDuplicates(HCLBlock block) {
    if (!TfPsiPatterns.VariableRootBlock.accepts(block)) return null;
    if (TfPsiPatterns.ConfigOverrideFile.accepts(block.getContainingFile())) return null;

    Module module = ExtensionsKt.getTerraformModule(block);
    String name = UtilKt.getNameElementUnquoted(block, 1);
    if (name == null) return null;

    List<HCLBlock> sameVariables = new ArrayList<>();
    for (Variable it : module.findVariables(name)) {
      if (!TfPsiPatterns.ConfigOverrideFile.accepts(it.getDeclaration().getContainingFile())) {
        sameVariables.add(it.getDeclaration());
      }
    }
    if (sameVariables.isEmpty()) return null;
    if (sameVariables.size() == 1 && sameVariables.get(0).equals(block)) {
      return null;
    }
    return sameVariables;
  }

  @Override
  public String getShortName() {
    return "TfDuplicatedVariable";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.duplicatedVariableInspectionDisplayName();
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

  @Override
  public @Nullable Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
