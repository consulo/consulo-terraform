// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.language.psi.PsiElement;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.hil.HILTokenTypes;
import org.intellij.terraform.hil.psi.ILExpression;
import org.intellij.terraform.hil.psi.ILLiteralExpression;
import org.intellij.terraform.hil.psi.ILMethodCallExpression;
import org.intellij.terraform.hil.psi.ILUnaryExpression;
import org.intellij.terraform.hil.psi.ILVariable;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class HILPsiImplUtils {
  private HILPsiImplUtils() {
  }

  public static @Nullable ILExpression getQualifier(ILMethodCallExpression expression) {
    ILExpression select = expression.getCallee();
    return select == expression.getMethod() ? null : select;
  }

  public static @Nullable ILVariable getMethod(ILMethodCallExpression expression) {
    PsiElement sibling = expression.getParameterList().getPrevSibling();
    if (sibling instanceof ILVariable variable) {
      return variable;
    }
    return null;
  }

  public static String getName(ILVariable variable) {
    return variable.getText();
  }

  public static String getUnquotedText(ILLiteralExpression literal) {
    PsiElement dqs = literal.getDoubleQuotedString();
    if (dqs != null) {
      return StringUtil.unquoteString(dqs.getText());
    }
    return literal.getText();
  }

  public static IElementType getOperationSign(ILUnaryExpression expression) {
    ASTNode[] nodes = expression.getNode().getChildren(HILTokenTypes.IL_UNARY_OPERATORS);
    if (nodes.length == 0) throw new java.util.NoSuchElementException("Array is empty.");
    return nodes[0].getElementType();
  }
}
