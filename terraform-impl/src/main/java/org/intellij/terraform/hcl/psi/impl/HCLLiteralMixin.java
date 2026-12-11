// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.language.ast.ASTNode;
import org.intellij.terraform.hcl.psi.HCLLiteral;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;

@NullMarked
public abstract class HCLLiteralMixin extends HCLValueWithReferencesMixin implements HCLLiteral {
  public HCLLiteralMixin(ASTNode node) {
    super(node);
  }

  @Override
  public String getUnquotedText() {
    if (this instanceof HCLStringLiteral stringLiteral) {
      return stringLiteral.getValue();
    }
    return this.getText();
  }
}
