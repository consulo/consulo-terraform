// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template;

import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.util.ProcessingContext;

class HclFileReferenceProvider extends PsiReferenceProvider {
  @Override
  public PsiReference[] getReferencesByElement(PsiElement element, ProcessingContext context) {
    return new PsiReference[]{new HclFileReference(element)};
  }
}
