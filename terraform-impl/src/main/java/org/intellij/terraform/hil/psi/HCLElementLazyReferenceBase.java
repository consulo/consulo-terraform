// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementResolveResult;
import consulo.language.psi.PsiReferenceBase;
import consulo.language.psi.ResolveResult;
import consulo.util.collection.ArrayUtil;
import org.intellij.terraform.hil.inspection.PsiFakeAwarePolyVariantReference;

import java.util.List;

public abstract class HCLElementLazyReferenceBase<T extends PsiElement> extends PsiReferenceBase.Poly<T> implements PsiFakeAwarePolyVariantReference {
  public HCLElementLazyReferenceBase(T from, boolean soft) {
    super(from, soft);
  }

  public abstract List<? extends PsiElement> resolve(boolean incompleteCode, boolean includeFake);

  @Override
  public ResolveResult[] multiResolve(boolean incompleteCode, boolean includeFake) {
    return PsiElementResolveResult.createResults(resolve(incompleteCode, includeFake));
  }

  @Override
  public ResolveResult[] multiResolve(boolean incompleteCode) {
    return multiResolve(incompleteCode, false);
  }

  @Override
  public Object[] getVariants() {
    return ArrayUtil.EMPTY_OBJECT_ARRAY;
  }
}
