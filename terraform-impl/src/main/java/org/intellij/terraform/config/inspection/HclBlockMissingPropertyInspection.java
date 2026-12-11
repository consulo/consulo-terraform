// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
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
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class HclBlockMissingPropertyInspection extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return UtilKt.isHclCompatiblePsiFile(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return MissingPropertyVisitor.create(holder, false);
  }

  @Override
  public SuppressQuickFix[] getBatchSuppressActions(@Nullable PsiElement element) {
    return super.getBatchSuppressActions(PsiTreeUtil.getParentOfType(element, HCLBlock.class, false));
  }

  @Override
  public String getShortName() {
    return "HclBlockMissingProperty";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.missingResourcePropertyInspectionDisplayName();
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HCLLocalize.hclFilesInspectionGroupDisplayName();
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
