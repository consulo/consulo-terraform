// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.content.scope.SearchScope;
import consulo.language.ast.ASTNode;
import consulo.language.impl.ast.LeafElement;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.util.IncorrectOperationException;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.hcl.psi.HCLVariable;
import java.util.Objects;

@NullMarked
public abstract class HCLVariableMixin extends HCLValueWithReferencesMixin implements HCLVariable {
  public HCLVariableMixin(ASTNode node) {
    super(node);
  }

  @Override
  public String getName() {
    return this.getText();
  }

  @Override
  public HCLVariable setName(String name) throws IncorrectOperationException {
    ASTNode node = Objects.requireNonNull(getFirstChild()).getNode();
    assert node instanceof LeafElement;
    ((LeafElement)node).replaceWithText(name);
    return this;
  }

  @Override
  public SearchScope getUseScope() {
    return ExtensionsKt.getTerraformSearchScope(this);
  }

  @Override
  public GlobalSearchScope getResolveScope() {
    return ExtensionsKt.getTerraformSearchScope(this);
  }
}
