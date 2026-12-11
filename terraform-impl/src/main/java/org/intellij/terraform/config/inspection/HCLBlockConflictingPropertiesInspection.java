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
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLNullLiteral;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@ExtensionImpl
public class HCLBlockConflictingPropertiesInspection extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return UtilKt.isTfOrTofuPsiFile(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return new MyEV(holder);
  }

  @Override
  public String getID() {
    return "ConflictingProperties";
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
    public void visitProperty(HCLProperty property) {
      ProgressIndicatorProvider.checkCanceled();
      if (!(property.getParent() instanceof HCLObject obj)) return;
      if (!(obj.getParent() instanceof HCLBlock block)) return;
      Map<String, PropertyOrBlockType> properties = TfModelHelper.getBlockProperties(block);
      if (property.getValue() instanceof HCLNullLiteral) return;
      doCheck(holder, property, property.getName(), obj, properties);
    }

    @Override
    @RequiredReadAction
    public void visitBlock(HCLBlock inner) {
      ProgressIndicatorProvider.checkCanceled();
      if (!(inner.getParent() instanceof HCLObject obj)) return;
      if (!(obj.getParent() instanceof HCLBlock block)) return;
      Map<String, PropertyOrBlockType> properties = TfModelHelper.getBlockProperties(block);
      doCheck(holder, inner, inner.getName(), obj, properties);
    }
  }

  @RequiredReadAction
  private static void doCheck(ProblemsHolder holder,
                              PsiElement element,
                              String name,
                              HCLObject obj,
                              Map<String, PropertyOrBlockType> properties) {
    ProgressIndicatorProvider.checkCanceled();
    PropertyOrBlockType pobt = properties.get(name);
    if (pobt == null) return;
    List<String> conflictsWithList = pobt.getConflictsWith();
    if (conflictsWithList == null) return;
    Set<String> conflictsWith = new HashSet<>(conflictsWithList);
    conflictsWith.remove(name);
    if (conflictsWith.isEmpty()) return;


    ProgressIndicatorProvider.checkCanceled();
    List<String> conflicts = new ArrayList<>();
    for (HCLProperty it : obj.getPropertyList()) {
      if (conflictsWith.contains(it.getName()) && !(it.getValue() instanceof HCLNullLiteral)) {
        conflicts.add(it.getName());
      }
    }

    ProgressIndicatorProvider.checkCanceled();
    // TODO: Better block name selection?
    for (HCLBlock it : obj.getBlockList()) {
      if (conflictsWith.contains(it.getName())) {
        conflicts.add(it.getName());
      }
    }

    if (conflicts.isEmpty()) return;

    // TODO: Add 'navigate to' and 'remove current element' quick fixes
    // TODO: Reuse quick fixes from TfDuplicatedInspectionBase
    holder.newProblem(HCLLocalize.conflictingResourcePropertyInspectionErrorMessage(String.join(", ", conflicts)))
      .range(element)
      .highlightType(ProblemHighlightType.GENERIC_ERROR_OR_WARNING)
      .create();
  }

  @Override
  public String getShortName() {
    return "HCLBlockConflictingProperties";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.conflictingResourcePropertyInspectionDisplayName();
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
