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
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.actions.TfInitActionKt;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

@ExtensionImpl
public class HCLDeprecatedElementInspection extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return UtilKt.isTfOrTofuPsiFile(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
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
      ProgressIndicatorProvider.checkCanceled();
      if (org.intellij.terraform.hcl.psi.UtilKt.getNameElementUnquoted(block, 0) == null) return;
      if (block.getObject() == null) return;
      Map<String, PropertyOrBlockType> properties = TfModelHelper.getBlockProperties(block);
      doCheck(block, holder, properties);
    }
  }

  @RequiredReadAction
  private static void doCheck(HCLBlock block, ProblemsHolder holder, Map<String, PropertyOrBlockType> properties) {
    if (properties.isEmpty()) return;
    HCLObject obj = block.getObject();
    if (obj == null) return;
    ProgressIndicatorProvider.checkCanceled();

    Map<String, PropertyOrBlockType> candidates = new LinkedHashMap<>();
    for (Map.Entry<String, PropertyOrBlockType> entry : properties.entrySet()) {
      if (entry.getValue().getDeprecated() != null) {
        candidates.put(entry.getKey(), entry.getValue());
      }
    }
    if (candidates.isEmpty()) return;

    ProgressIndicatorProvider.checkCanceled();
    if (candidates.values().stream().anyMatch(it -> it instanceof PropertyType)) {
      for (HCLProperty hclProperty : obj.getPropertyList()) {
        String name = hclProperty.getName();
        PropertyOrBlockType candidate = candidates.get(name);
        String reason = candidate != null ? candidate.getDeprecated() : null;
        if (reason != null) {
          holder.newProblem(HCLLocalize.deprecatedElementInspectionDeprecatedPropertyErrorMessage(name, reason, !reason.isEmpty() ? 0 : 1))
            .range(hclProperty)
            .highlightType(ProblemHighlightType.LIKE_DEPRECATED)
            .withOptionalFix(TfInitActionKt.createQuickFixNotInitialized(block))
            .create();
        }
      }
    }

    ProgressIndicatorProvider.checkCanceled();
    if (candidates.values().stream().anyMatch(it -> it instanceof BlockType)) {
      for (HCLBlock hclBlock : obj.getBlockList()) {
        String name = hclBlock.getName();
        PropertyOrBlockType candidate = candidates.get(name);
        String reason = candidate != null ? candidate.getDeprecated() : null;
        if (reason != null) {
          holder.newProblem(HCLLocalize.deprecatedElementInspectionDeprecatedBlockErrorMessage(name, reason, !reason.isEmpty() ? 0 : 1))
            .range(hclBlock)
            .highlightType(ProblemHighlightType.LIKE_DEPRECATED)
            .create();
        }
      }
    }
  }

  @Override
  public String getShortName() {
    return "HCLDeprecatedElement";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.deprecatedElementInspectionDisplayName();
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
    return HighlightDisplayLevel.WEAK_WARNING;
  }

  @Override
  public @Nullable Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
