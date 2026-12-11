// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiElementVisitor;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import consulo.util.lang.Pair;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@ExtensionImpl
public class TfDuplicatedProviderInspection extends TfDuplicatedInspectionBase {

  @Override
  public PsiElementVisitor createVisitor(ProblemsHolder holder) {
    return new MyEV(holder);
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
      List<HCLBlock> duplicates = getDuplicates(block);
      if (duplicates == null) return;
      String fqn = ExtensionsKt.getProviderFQName(block);
      if (fqn == null) return;
      holder.newProblem(HCLLocalize.duplicatedProviderInspectionDisplayNameMultipleDeclarationErrorMessage(fqn))
        .range(block)
        .highlightType(ProblemHighlightType.GENERIC_ERROR)
        .withFixes(getDefaultFixes(block, duplicates))
        .create();
    }
  }

  private static @Nullable List<HCLBlock> getDuplicates(HCLBlock block) {
    if (!TfPsiPatterns.ProviderRootBlock.accepts(block)) return null;
    if (TfPsiPatterns.ConfigOverrideFile.accepts(block.getContainingFile())) return null;

    Module module = ExtensionsKt.getTerraformModule(block);
    String fqn = ExtensionsKt.getProviderFQName(block);
    if (fqn == null) return null;

    List<HCLBlock> sameProviders = new ArrayList<>();
    for (Pair<HCLBlock, String> it : module.getDefinedProviders()) {
      if (fqn.equals(it.getSecond()) && !TfPsiPatterns.ConfigOverrideFile.accepts(it.getFirst().getContainingFile())) {
        sameProviders.add(it.getFirst());
      }
    }
    if (sameProviders.isEmpty()) return null;
    if (sameProviders.size() == 1 && sameProviders.get(0).equals(block)) {
      return null;
    }
    return sameProviders;
  }

  @Override
  public String getShortName() {
    return "TfDuplicatedProvider";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.duplicatedProviderInspectionDisplayName();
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
