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
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@ExtensionImpl
public class TfDuplicatedOutputInspection extends TfDuplicatedInspectionBase {

  @Override
  public PsiElementVisitor createVisitor(ProblemsHolder holder) {
    return new OutputBlockVisitor(holder);
  }

  public class OutputBlockVisitor extends HCLElementVisitor {
    private final ProblemsHolder holder;

    public OutputBlockVisitor(ProblemsHolder holder) {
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
      holder.newProblem(HCLLocalize.duplicatedOutputInspectionOutputDeclaredMultipleTimesErrorMessage(name))
        .range(block)
        .highlightType(ProblemHighlightType.GENERIC_ERROR)
        .withFixes(ArrayUtil.mergeArrays(new LocalQuickFix[]{new RenameBlockQuickFix(), new DeleteBlockQuickFix()},
                                         getDefaultFixes(block, duplicates)))
        .create();
    }
  }

  private static @Nullable List<HCLBlock> getDuplicates(HCLBlock block) {
    if (!TfPsiPatterns.OutputRootBlock.accepts(block)) return null;
    boolean inOverride = TfPsiPatterns.ConfigOverrideFile.accepts(block.getContainingFile());
    if (inOverride) return null;

    Module module = ExtensionsKt.getTerraformModule(block);
    String name = UtilKt.getNameElementUnquoted(block, 1);
    if (name == null) return null;

    List<HCLBlock> sameOutputs = new ArrayList<>();
    for (HCLBlock it : module.getDefinedOutputs()) {
      if (name.equals(UtilKt.getNameElementUnquoted(it, 1)) && !TfPsiPatterns.ConfigOverrideFile.accepts(it.getContainingFile())) {
        sameOutputs.add(it);
      }
    }
    if (sameOutputs.isEmpty()) return null;
    if (sameOutputs.size() == 1 && sameOutputs.get(0).equals(block)) {
      return null;
    }
    return sameOutputs;
  }

  @Override
  public String getShortName() {
    return "TfDuplicatedOutput";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.duplicatedOutputInspectionDisplayName();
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
