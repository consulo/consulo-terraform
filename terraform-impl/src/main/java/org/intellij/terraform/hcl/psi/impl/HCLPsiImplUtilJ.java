// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.document.util.TextRange;
import consulo.language.ast.IElementType;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiWhiteSpace;
import consulo.language.psi.ReferenceProvidersRegistry;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.navigation.ItemPresentation;
import consulo.util.lang.Pair;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLBinaryExpression;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLBooleanLiteral;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLForArrayExpression;
import org.intellij.terraform.hcl.psi.HCLForIntro;
import org.intellij.terraform.hcl.psi.HCLForObjectExpression;
import org.intellij.terraform.hcl.psi.HCLHeredocContent;
import org.intellij.terraform.hcl.psi.HCLHeredocLiteral;
import org.intellij.terraform.hcl.psi.HCLHeredocMarker;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLLiteral;
import org.intellij.terraform.hcl.psi.HCLMethodCallExpression;
import org.intellij.terraform.hcl.psi.HCLNumberLiteral;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLSelectExpression;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.HCLUnaryExpression;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

@NullMarked
public final class HCLPsiImplUtilJ {
  public static String getName(HCLProperty property) {
    return HCLPsiImplUtils.getName(property);
  }

  public static String getName(HCLBlock block) {
    return HCLPsiImplUtils.getName(block);
  }

  public static String getFullName(HCLBlock block) {
    return HCLPsiImplUtils.getFullName(block);
  }

  public static HCLExpression getNameElement(HCLProperty property) {
    return HCLPsiImplUtils.getNameElement(property);
  }

  public static HCLElement[] getNameElements(HCLBlock block) {
    return HCLPsiImplUtils.getNameElements(block);
  }

  @Nullable
  public static HCLExpression getValue(HCLProperty property) {
    return HCLPsiImplUtils.getValue(property);
  }

  @Nullable
  public static HCLObject getObject(HCLBlock block) {
    return HCLPsiImplUtils.getObject(block);
  }

  public static boolean isQuotedString(HCLLiteral literal) {
    return HCLPsiImplUtils.isQuotedString(literal);
  }

  public static ItemPresentation getPresentation(HCLProperty property) {
    return HCLPsiImplUtils.getPresentation(property);
  }

  public static ItemPresentation getPresentation(HCLBlock block) {
    return HCLPsiImplUtils.getPresentation(block);
  }

  public static ItemPresentation getPresentation(HCLArray array) {
    return HCLPsiImplUtils.getPresentation(array);
  }

  public static ItemPresentation getPresentation(HCLObject o) {
    return HCLPsiImplUtils.getPresentation(o);
  }

  public static List<consulo.util.lang.Pair<consulo.document.util.TextRange, String>> getTextFragments(HCLStringLiteral literal) {
    return JavaUtil.getTextFragments(literal);
  }

  @Nullable
  public static HCLProperty findProperty(HCLObject object, String name) {
    return HCLPsiImplUtils.findProperty(object, name);
  }

  public static List<HCLBlock> getBlockList(HCLObject object) {
    return PsiTreeUtil.getChildrenOfTypeAsList(object, HCLBlock.class);
  }

  public static List<HCLExpression> getElements(HCLObject object) {
    return PsiTreeUtil.getChildrenOfTypeAsList(object, HCLExpression.class);
  }

  public static String getValue(HCLStringLiteral literal) {
    return HCLPsiImplUtils.getValue(literal);
  }

  public static char getQuoteSymbol(HCLStringLiteral literal) {
    return HCLPsiImplUtils.getQuoteSymbol(literal);
  }

  public static String getValue(HCLHeredocLiteral literal) {
    return HCLPsiImplUtils.getValue(literal);
  }

  public static boolean isIndented(HCLHeredocLiteral literal) {
    return HCLPsiImplUtils.isIndented(literal);
  }

  @Nullable
  public static Integer getIndentation(HCLHeredocLiteral literal) {
    return HCLPsiImplUtils.getIndentation(literal);
  }

  @Nullable
  public static Integer getMinimalIndentation(HCLHeredocContent content) {
    return HCLPsiImplUtils.getMinimalIndentation(content);
  }

  public static String getValue(HCLHeredocContent content) {
    return HCLPsiImplUtils.getValue(content, 0);
  }

  public static List<String> getLines(HCLHeredocContent content) {
    return HCLPsiImplUtils.getLines(content);
  }

  public static List<CharSequence> getLinesRaw(HCLHeredocContent content) {
    return HCLPsiImplUtils.getLinesRaw(content);
  }

  public static int getLinesCount(HCLHeredocContent content) {
    return HCLPsiImplUtils.getLinesCount(content);
  }

  public static List<consulo.util.lang.Pair<consulo.document.util.TextRange, String>> getTextFragments(HCLHeredocContent literal) {
    return JavaUtil.getTextFragments(literal);
  }

  public static String getName(HCLHeredocMarker marker) {
    return HCLPsiImplUtils.getName(marker);
  }

  public static boolean getValue(HCLBooleanLiteral literal) {
    return HCLPsiImplUtils.getValue(literal);
  }

  public static Number getValue(HCLNumberLiteral literal) {
    return HCLPsiImplUtils.getValue(literal);
  }

  public static String getId(HCLIdentifier identifier) {
    return HCLPsiImplUtils.getId(identifier);
  }

  @Nullable
  public static HCLIdentifier getVar1(HCLForIntro intro) {
    // May be null in case of incomplete 'for', e.g. '[for :]'
    return PsiTreeUtil.getChildOfType(intro, HCLIdentifier.class);
  }

  @Nullable
  public static HCLIdentifier getVar2(HCLForIntro intro) {
    final HCLIdentifier var1 = getVar1(intro);
    final PsiElement next = PsiTreeUtil.skipSiblingsForward(var1, PsiWhiteSpace.class);
    if (next != null && next.getNode().getElementType() == HCLElementTypes.COMMA) {
      return PsiTreeUtil.getNextSiblingOfType(next, HCLIdentifier.class);
    }
    return null;
  }

  @Nullable
  public static HCLExpression getContainer(HCLForIntro intro) {
    final HCLIdentifier var1 = getVar1(intro);
    final HCLIdentifier var2 = getVar2(intro);
    // May be null in case of incomplete 'for', e.g. '[for a in ]'
    return PsiTreeUtil.getNextSiblingOfType(var2 != null ? var2 : var1, HCLExpression.class);
  }

  @Nullable
  public static HCLExpression getExpression(HCLForArrayExpression expression) {
    //noinspection ConstantConditions
    return PsiTreeUtil.getChildOfType(expression, HCLExpression.class);
  }

  @Nullable
  public static HCLExpression getKey(HCLForObjectExpression expression) {
    //noinspection ConstantConditions
    return PsiTreeUtil.getChildOfType(expression, HCLExpression.class);
  }

  @Nullable
  public static HCLExpression getValue(HCLForObjectExpression expression) {
    //noinspection ConstantConditions
    return PsiTreeUtil.getNextSiblingOfType(getKey(expression), HCLExpression.class);
  }

  public static boolean isGrouping(HCLForObjectExpression expression) {
    return expression.getNode().findChildByType(HCLElementTypes.OP_ELLIPSIS) != null;
  }

  public static IElementType getOperationSign(HCLUnaryExpression expression) {
    return expression.getNode().getChildren(HCLTokenTypes.HCL_UNARY_OPERATORS)[0].getElementType();
  }

  public static IElementType getOperationSign(HCLBinaryExpression expression) {
    return Objects.requireNonNull(Objects.requireNonNull(expression.getNode().getFirstChildNode()).getTreeNext()).getElementType();
  }

  public static HCLIdentifier getMethod(HCLMethodCallExpression expression) {
    return expression.getCallee();
  }

  public static PsiReference[] getReferences(HCLSelectExpression select) {
    return ReferenceProvidersRegistry.getReferencesFromProviders(select);
  }

  @Nullable
  public static PsiReference getReference(HCLSelectExpression select) {
    PsiReference[] refs = getReferences(select);
    return refs.length != 0 ? refs[0] : null;
  }
}
