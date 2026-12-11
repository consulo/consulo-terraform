// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.language.ast.ASTNode;
import consulo.language.psi.PsiReference;
import consulo.language.psi.ReferenceProvidersRegistry;
import org.jspecify.annotations.Nullable;

@NullMarked
public abstract class HCLValueWithReferencesMixin extends HCLElementImpl {
  private final Object myRefLock = new Object();
  private long myModCount = -1;
  private PsiReference[] myRefs = PsiReference.EMPTY_ARRAY;

  public HCLValueWithReferencesMixin(ASTNode node) {
    super(node);
  }

  @Override
  public PsiReference[] getReferences() {
    long count = getManager().getModificationTracker().getModificationCount();
    if (count != myModCount) {
      synchronized (myRefLock) {
        myRefs = ReferenceProvidersRegistry.getReferencesFromProviders(this);
        myModCount = count;
      }
    }
    return myRefs;
  }

  @Override
  public @Nullable PsiReference getReference() {
    PsiReference[] references = getReferences();
    return references.length > 0 ? references[0] : null;
  }
}
