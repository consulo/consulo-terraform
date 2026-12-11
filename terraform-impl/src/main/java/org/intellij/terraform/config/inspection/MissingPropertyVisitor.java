// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.application.progress.ProgressIndicatorProvider;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.actions.TfInitActionKt;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.ModuleKt;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.intellij.terraform.config.patterns.TfPsiPatterns.ConfigOverrideFile;
import static org.intellij.terraform.config.patterns.TfPsiPatterns.DynamicBlock;
import static org.intellij.terraform.config.patterns.TfPsiPatterns.ModuleWithEmptySource;

public class MissingPropertyVisitor extends HCLElementVisitor {
  private static final int DisplayLimit = 5;

  private final ProblemsHolder holder;
  private final boolean recursive;

  public MissingPropertyVisitor(ProblemsHolder holder, boolean recursive) {
    this.holder = holder;
    this.recursive = recursive;
  }

  public ProblemsHolder getHolder() {
    return holder;
  }

  public boolean getRecursive() {
    return recursive;
  }

  @Override
  @RequiredReadAction
  public void visitBlock(HCLBlock block) {
    ProgressIndicatorProvider.checkCanceled();
    if (org.intellij.terraform.hcl.psi.UtilKt.getNameElementUnquoted(block, 0) == null) return;
    HCLObject obj = block.getObject();
    if (obj == null) return;
    // TODO: Generify
    if (ModuleWithEmptySource.accepts(block)) {
      // Check 'source' and report missing one
      doCheck(block, holder, TfTypeModel.Module.getProperties());
      return;
    }
    if (ConfigOverrideFile.accepts(block.getContainingFile())) return;
    Map<String, PropertyOrBlockType> properties = TfModelHelper.getBlockProperties(block);
    doCheck(block, holder, properties);
    if (recursive) {
      visitElement(obj);
    }
  }

  @Override
  public void visitElement(HCLElement element) {
    super.visitElement(element);
    if (recursive) {
      element.acceptChildren(this);
    }
  }

  @RequiredReadAction
  private void doCheck(HCLBlock block, ProblemsHolder holder, Map<String, PropertyOrBlockType> properties) {
    if (properties.isEmpty()) return;
    HCLObject obj = block.getObject();
    if (obj == null) return;
    ProgressIndicatorProvider.checkCanceled();

    List<PropertyOrBlockType> candidates = new ArrayList<>();
    for (PropertyOrBlockType it : properties.values()) {
      if (it.getRequired() && !(it instanceof PropertyType propertyType && propertyType.getHasDefault())) {
        candidates.add(it);
      }
    }
    if (candidates.isEmpty()) return;

    Set<String> configured = new HashSet<>();
    for (HCLProperty it : obj.getPropertyList()) {
      configured.add(it.getName());
    }
    for (HCLBlock it : obj.getBlockList()) {
      if (DynamicBlock.accepts(it)) {
        configured.add(it.getName());
      }
      else {
        configured.add(it.getFullName());
      }
    }

    ProgressIndicatorProvider.checkCanceled();

    List<PropertyOrBlockType> required = new ArrayList<>();
    for (PropertyOrBlockType candidate : candidates) {
      List<String> conflictsWith = candidate.getConflictsWith();
      boolean conflicts = conflictsWith != null && conflictsWith.stream().anyMatch(configured::contains);
      if (!(configured.contains(candidate.getName()) || conflicts)) {
        required.add(candidate);
      }
    }
    if (required.isEmpty()) return;

    List<PropertyOrBlockType> requiredProps = new ArrayList<>();
    List<PropertyOrBlockType> requiredBlocks = new ArrayList<>();
    for (PropertyOrBlockType it : required) {
      if (it instanceof PropertyType) requiredProps.add(it);
      if (it instanceof BlockType) requiredBlocks.add(it);
    }
    requiredProps.sort(Comparator.comparing(PropertyOrBlockType::getName));
    requiredBlocks.sort(Comparator.comparing(PropertyOrBlockType::getName));

    required = new ArrayList<>(requiredProps);
    required.addAll(requiredBlocks);

    ProgressIndicatorProvider.checkCanceled();
    PsiElement nameOfBlock = HCLPsiUtil.getIdentifierPsi(block);
    if (nameOfBlock == null) return;
    int size = required.size();
    StringBuilder names = new StringBuilder();
    for (int i = 0; i < size; i++) {
      if (i > 0) names.append(", ");
      if (i >= DisplayLimit) {
        names.append("...");
        break;
      }
      names.append(required.get(i).getName());
    }
    if (size > DisplayLimit) {
      names.append(" [").append(size).append("]");
    }
    LocalQuickFix notInitializedFix = TfInitActionKt.createQuickFixNotInitialized(nameOfBlock);
    LocalQuickFix disableDeepSearchFix = ModuleKt.createDisableDeepVariableSearchQuickFix();
    holder.newProblem(HCLLocalize.missingResourcePropertyInspectionRequiredPropertiesErrorMessage(names.toString()))
      .range(nameOfBlock)
      .highlightType(ProblemHighlightType.GENERIC_ERROR_OR_WARNING)
      .withFix(new AddResourcePropertiesFix(required))
      .withOptionalFix(notInitializedFix)
      .withOptionalFix(disableDeepSearchFix)
      .create();
  }

  public static PsiElementVisitor create(ProblemsHolder holder, boolean recursive) {
    PsiFile psiFile = holder.getFile();
    if (!UtilKt.isHclCompatiblePsiFile(psiFile)) {
      return EMPTY_VISITOR;
    }
    return new MissingPropertyVisitor(holder, recursive);
  }
}
