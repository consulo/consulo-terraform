// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.psi;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;

// TODO: Fix renaming: add range to reference
public final class DependsOnReferenceProvider extends PsiReferenceProvider {
  public static final DependsOnReferenceProvider INSTANCE = new DependsOnReferenceProvider();

  private DependsOnReferenceProvider() {
  }

  @Override
  @RequiredReadAction
  public PsiReference[] getReferencesByElement(PsiElement element, ProcessingContext context) {
    if (!(element instanceof HCLStringLiteral literal)) return PsiReference.EMPTY_ARRAY;
    if (!(literal.getParent() instanceof HCLArray)) return PsiReference.EMPTY_ARRAY;
    if (!HCLPsiUtil.isPropertyValue(literal.getParent())) return PsiReference.EMPTY_ARRAY;
    return new PsiReference[]{new DependsOnLazyReference(literal)};
  }
}
