// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.reference;

import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.psi.path.FileReferenceSet;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;

public final class HclSourcePropertyReferenceProvider extends PsiReferenceProvider {
  public static final HclSourcePropertyReferenceProvider INSTANCE = new HclSourcePropertyReferenceProvider();

  private HclSourcePropertyReferenceProvider() {
  }

  @Override
  public PsiReference[] getReferencesByElement(PsiElement element, ProcessingContext context) {
    if (!(element instanceof HCLStringLiteral) || !HCLPsiUtil.isPropertyValue(element)) {
      return PsiReference.EMPTY_ARRAY;
    }
    return FileReferenceSet.createSet(element, true, false, false).getAllReferences();
  }
}
