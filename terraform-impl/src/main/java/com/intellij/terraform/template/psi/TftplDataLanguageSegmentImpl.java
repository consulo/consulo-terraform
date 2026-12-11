// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.psi;

import consulo.language.ast.ASTNode;
import consulo.language.impl.psi.ASTWrapperPsiElement;
import consulo.language.psi.PsiElementVisitor;

public class TftplDataLanguageSegmentImpl extends ASTWrapperPsiElement implements TftplDataLanguageSegment {

  public TftplDataLanguageSegmentImpl(ASTNode node) {
    super(node);
  }

  public void accept(TftplVisitor visitor) {
    visitor.visitDataLanguageSegment(this);
  }

  @Override
  public void accept(PsiElementVisitor visitor) {
    if (visitor instanceof TftplVisitor) {
      accept((TftplVisitor)visitor);
    }
    else {
      super.accept(visitor);
    }
  }
}
