// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.psi;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.util.ProcessingContext;

public final class WebDocumentationReferenceProvider extends PsiReferenceProvider {
  public static final WebDocumentationReferenceProvider INSTANCE = new WebDocumentationReferenceProvider();

  private WebDocumentationReferenceProvider() {
  }

  @Override
  @RequiredReadAction
  public PsiReference[] getReferencesByElement(PsiElement element, ProcessingContext context) {
    TfDocReference webReference = new TfDocReference(element);
    return new PsiReference[]{webReference};
  }
}
