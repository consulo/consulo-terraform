// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.language.ast.ASTNode;
import consulo.language.impl.psi.ASTWrapperPsiElement;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.hcl.psi.HCLElement;

/**
 * @author Mikhail Golubev
 */
@NullMarked
public class HCLElementImpl extends ASTWrapperPsiElement implements HCLElement {
  public HCLElementImpl(ASTNode node) {
    super(node);
  }

  @Override
  public String toString() {
    String className = getClass().getSimpleName();
    return StringUtil.trimEnd(className, "Impl");
  }
}
