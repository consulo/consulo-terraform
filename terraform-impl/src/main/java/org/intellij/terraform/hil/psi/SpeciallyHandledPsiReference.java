// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiPolyVariantReference;
import consulo.language.psi.PsiReference;
import org.intellij.terraform.hil.inspection.PsiFakeAwarePolyVariantReference;

import java.util.List;

public interface SpeciallyHandledPsiReference extends PsiPolyVariantReference, PsiFakeAwarePolyVariantReference {
  void collectReferences(PsiElement element, String name, List<PsiReference> found);
}
