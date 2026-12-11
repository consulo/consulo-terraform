// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.hints;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.editor.codeVision.CodeVisionAnchorKind;
import consulo.language.editor.codeVision.CodeVisionRelativeOrdering;
import consulo.language.editor.impl.codeVision.ReferencesCodeVisionProvider;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.search.PsiSearchHelper;
import consulo.language.psi.search.ReferencesSearch;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.model.ModuleKt;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@ExtensionImpl
public class TfReferencesCodeVisionProvider extends ReferencesCodeVisionProvider {
  public static final String ID = "tf.references";

  /**
   * Default of the "org.intellij.terraform.code.vision.usages.limit" setting (advanced settings are not supported by the platform).
   */
  public static final int TF_USAGES_LIMIT = 50;

  @Override
  @RequiredReadAction
  public boolean acceptsFile(PsiFile file) {
    return UtilKt.isTfOrTofuPsiFile(file);
  }

  @Override
  public boolean acceptsElement(PsiElement element) {
    if (element instanceof HCLBlock) {
      return TfPsiPatterns.VariableRootBlock.accepts(element) ||
             TfPsiPatterns.DataSourceRootBlock.accepts(element) ||
             TfPsiPatterns.ResourceRootBlock.accepts(element);
    }
    if (element instanceof HCLProperty) {
      return TfPsiPatterns.LocalProperty.accepts(element);
    }
    return false;
  }

  @Override
  @RequiredReadAction
  public @Nullable String getHint(PsiElement element, PsiFile file) {
    if (!(element instanceof HCLElement hclElement)) {
      return null;
    }

    String name = org.intellij.terraform.hcl.psi.UtilKt.getReferenceName(hclElement);
    if (name == null) return null;

    Project project = element.getProject();
    GlobalSearchScope scope = ModuleKt.restrictToTerraformFiles(GlobalSearchScope.projectScope(project), project);
    PsiSearchHelper.SearchCostResult costSearch = PsiSearchHelper.getInstance(project).isCheapEnoughToSearch(name, scope, file, null);
    if (costSearch == PsiSearchHelper.SearchCostResult.TOO_MANY_OCCURRENCES) {
      return HCLLocalize.terraformInlayHintsIndefiniteUsagesText().get();
    }

    AtomicInteger usagesCount = new AtomicInteger();
    int limit = TF_USAGES_LIMIT;

    ReferencesSearch.search(new ReferencesSearch.SearchParameters(element, scope, false))
      .allowParallelProcessing()
      .forEach(it -> it == null || usagesCount.incrementAndGet() <= limit);

    int result = usagesCount.get();
    // the generated localize method accepts the count only: the "+" suffix for counts over the limit is not shown
    return HCLLocalize.terraformInlayHintsUsagesText(Math.min(result, limit)).get();
  }

  @Override
  public List<CodeVisionRelativeOrdering> getRelativeOrderings() {
    return List.of();
  }

  @Override
  public CodeVisionAnchorKind getDefaultAnchor() {
    // TfCodeVisionDefaultSettings: the default position of the Terraform code vision entries
    return CodeVisionAnchorKind.Right;
  }

  @Override
  public String getId() {
    return ID;
  }
}
