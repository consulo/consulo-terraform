// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.language.ast.ASTNode;
import consulo.language.psi.PsiReference;
import consulo.language.psi.ReferenceProvidersRegistry;
import org.jspecify.annotations.Nullable;

@NullMarked
public class ILExpressionWithReference extends ILExpressionBase {

  public ILExpressionWithReference(ASTNode node) {
    super(node);
  }

  @Override
  public PsiReference[] getReferences() {
    return ReferenceProvidersRegistry.getReferencesFromProviders(this);
  }

  @Override
  public @Nullable PsiReference getReference() {
    PsiReference[] references = getReferences();
    return references.length > 0 ? references[0] : null;
  }

}
