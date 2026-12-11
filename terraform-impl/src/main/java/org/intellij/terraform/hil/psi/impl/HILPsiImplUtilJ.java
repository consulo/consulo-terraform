// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.language.ast.IElementType;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.ReferenceProvidersRegistry;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.util.collection.SmartList;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hil.psi.ForVariable;
import org.intellij.terraform.hil.psi.ILBinaryExpression;
import org.intellij.terraform.hil.psi.ILExpression;
import org.intellij.terraform.hil.psi.ILLiteralExpression;
import org.intellij.terraform.hil.psi.ILMethodCallExpression;
import org.intellij.terraform.hil.psi.ILObject;
import org.intellij.terraform.hil.psi.ILProperty;
import org.intellij.terraform.hil.psi.ILSelectExpression;
import org.intellij.terraform.hil.psi.ILTemplateForBlockExpression;
import org.intellij.terraform.hil.psi.ILUnaryExpression;
import org.intellij.terraform.hil.psi.ILVariable;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

@NullMarked
public final class HILPsiImplUtilJ {

  @Nullable
  public static ILExpression getQualifier(ILMethodCallExpression expression) {
    return HILPsiImplUtils.getQualifier(expression);
  }

  @Nullable
  public static ILVariable getMethod(ILMethodCallExpression expression) {
    return HILPsiImplUtils.getMethod(expression);
  }

  public static String getUnquotedText(ILLiteralExpression literal) {
    return HILPsiImplUtils.getUnquotedText(literal);
  }

  public static IElementType getOperationSign(ILUnaryExpression expression) {
    return HILPsiImplUtils.getOperationSign(expression);
  }

  public static IElementType getOperationSign(ILBinaryExpression expression) {
    return Objects.requireNonNull(Objects.requireNonNull(expression.getNode().getFirstChildNode()).getTreeNext()).getElementType();
  }

  public static PsiReference[] getReferences(ILSelectExpression select) {
    return ReferenceProvidersRegistry.getReferencesFromProviders(select);
  }

  @Nullable
  public static PsiReference getReference(ILSelectExpression select) {
    PsiReference[] refs = getReferences(select);
    return refs.length != 0 ? refs[0] : null;
  }

  public static String getName(ILProperty property) {
    return StringUtil.unescapeStringCharacters(HCLPsiUtil.stripQuotes(property.getNameElement().getText()));
  }

  public static ILExpression getNameElement(ILProperty property) {
    PsiElement firstChild = property.getFirstChild();
    if (!(firstChild instanceof ILExpression)) {
      throw new IllegalStateException("Excepted expression, got " + (firstChild == null ? "null" : firstChild.getClass().getName()));
    }
    return ((ILExpression)firstChild);
  }

  @Nullable
  public static ILExpression getValue(ILProperty property) {
    return PsiTreeUtil.getNextSiblingOfType(getNameElement(property), ILExpression.class);
  }

  public static List<ILExpression> getElements(ILObject object) {
    return PsiTreeUtil.getChildrenOfTypeAsList(object, ILExpression.class);
  }

  public static List<ForVariable> getLoopVariables(ILTemplateForBlockExpression forBlockExpression) {
    ForVariable[] variables = PsiTreeUtil.getChildrenOfType(forBlockExpression.getForCondition(), ForVariable.class);
    if (variables == null || variables.length == 0) return Collections.emptyList();
    return new SmartList<>(variables);
  }
}
