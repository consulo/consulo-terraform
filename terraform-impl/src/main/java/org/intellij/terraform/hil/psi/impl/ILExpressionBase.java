// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.language.ast.ASTNode;
import consulo.language.impl.psi.ASTWrapperPsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.hil.psi.ILExpression;
import org.intellij.terraform.hil.psi.ILGeneratedVisitor;

@NullMarked
public abstract class ILExpressionBase extends ASTWrapperPsiElement implements ILExpression {

  public ILExpressionBase(ASTNode node) {
    super(node);
  }

  public void accept(ILGeneratedVisitor visitor) {
    visitor.visitElement(this);
  }

  @Override
  public void accept(PsiElementVisitor visitor) {
    if (visitor instanceof ILGeneratedVisitor ilVisitor) accept(ilVisitor);
    else super.accept(visitor);
  }

  @Override
  public String toString() {
    String name = this.getClass().getSimpleName();
    String trimmed = StringUtil.trimEnd(name, "Impl");
    if (trimmed.startsWith("ILBinary")) return "ILBinaryExpression";
    if ("ILLiteralExpression".equals(trimmed) || "ILParameterListExpression".equals(trimmed)) {
      return StringUtil.trimEnd(trimmed, "Expression");
    }
    return trimmed;
  }

}
