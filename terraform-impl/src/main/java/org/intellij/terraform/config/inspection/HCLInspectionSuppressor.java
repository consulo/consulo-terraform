// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.codeStyle.CodeStyle;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.editor.inspection.AbstractBatchSuppressByNoInspectionCommentFix;
import consulo.language.editor.inspection.InspectionSuppressor;
import consulo.language.editor.inspection.SuppressQuickFix;
import consulo.language.editor.inspection.SuppressionUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.formatter.HclCodeStyle;
import org.intellij.terraform.hcl.formatter.LineCommenterPrefix;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.jspecify.annotations.Nullable;

import java.util.regex.Pattern;

@ExtensionImpl
public class HCLInspectionSuppressor implements InspectionSuppressor {
  @Override
  @RequiredReadAction
  public boolean isSuppressedFor(PsiElement element, String toolId) {
    return getSuppressedInBlock(element, toolId) != null || getSuppressedProperty(element, toolId) != null;
  }

  @RequiredReadAction
  private static @Nullable PsiElement getSuppressedInBlock(PsiElement element, String toolId) {
    return SuppressionUtil.getStatementToolSuppressedIn(element, toolId, HCLBlock.class, getInlineCommentPattern(element));
  }

  @RequiredReadAction
  private static @Nullable PsiElement getSuppressedProperty(PsiElement element, String toolId) {
    return SuppressionUtil.getStatementToolSuppressedIn(element, toolId, HCLProperty.class, getInlineCommentPattern(element));
  }

  private static Pattern getInlineCommentPattern(PsiElement element) {
    CodeStyleSettings settings = CodeStyle.getSettings(element.getContainingFile());
    LineCommenterPrefix commenter = HclCodeStyle.getValues(settings).get(HclCodeStyle.LINE_COMMENTER_CHARACTER);
    return Pattern.compile(commenter.getPrefix() + SuppressionUtil.COMMON_SUPPRESS_REGEXP + ".*");
  }

  @Override
  public SuppressQuickFix[] getSuppressActions(@Nullable PsiElement element, String toolId) {
    if (element == null) return SuppressQuickFix.EMPTY_ARRAY;

    return new SuppressQuickFix[]{new BlockSuppressQuickFix(toolId), new PropertySuppressQuickFix(toolId)};
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }

  private static final class BlockSuppressQuickFix extends AbstractBatchSuppressByNoInspectionCommentFix {
    BlockSuppressQuickFix(String toolId) {
      super(toolId, false);
    }

    @Override
    public @Nullable PsiElement getContainer(@Nullable PsiElement context) {
      return PsiTreeUtil.getParentOfType(context, HCLBlock.class);
    }

    @Override
    public LocalizeValue getText() {
      return HCLLocalize.suppressInspectionBlockActionName();
    }
  }

  private static final class PropertySuppressQuickFix extends AbstractBatchSuppressByNoInspectionCommentFix {
    PropertySuppressQuickFix(String toolId) {
      super(toolId, false);
    }

    @Override
    public @Nullable PsiElement getContainer(@Nullable PsiElement context) {
      return PsiTreeUtil.getParentOfType(context, HCLProperty.class);
    }

    @Override
    public LocalizeValue getText() {
      return HCLLocalize.suppressInspectionPropertyActionName();
    }
  }
}
