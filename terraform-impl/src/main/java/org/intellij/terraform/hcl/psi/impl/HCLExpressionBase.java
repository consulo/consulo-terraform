// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.language.ast.ASTNode;
import consulo.language.impl.psi.ASTWrapperPsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLExpression;

@NullMarked
public abstract class HCLExpressionBase extends ASTWrapperPsiElement implements HCLExpression {
  public HCLExpressionBase(ASTNode node) {
    super(node);
  }

  public void accept(HCLElementVisitor visitor) {
    visitor.visitExpression(this);
  }

  @Override
  public void accept(PsiElementVisitor visitor) {
    if (visitor instanceof HCLElementVisitor hclVisitor) accept(hclVisitor);
    else super.accept(visitor);
  }

  @Override
  public String toString() {
    String name = this.getClass().getSimpleName();
    return StringUtil.trimEnd(name, "Impl");
  }
}
