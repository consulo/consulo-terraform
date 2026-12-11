// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.stack.component;

import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.hcl.psi.HCLIdentifier;

public final class TfComponentKeyPropertyRefProvider extends PsiReferenceProvider {
  public static final TfComponentKeyPropertyRefProvider INSTANCE = new TfComponentKeyPropertyRefProvider();

  private TfComponentKeyPropertyRefProvider() {
  }

  @Override
  public PsiReference[] getReferencesByElement(PsiElement element, ProcessingContext context) {
    if (!(element instanceof HCLIdentifier identifier)) return PsiReference.EMPTY_ARRAY;

    return new PsiReference[]{new InputOrProviderReference(identifier)};
  }
}
