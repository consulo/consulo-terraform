// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.psi;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hil.psi.HCLElementLazyReference;

import java.util.Collections;
import java.util.List;

public final class RequiredProvidersReference extends PsiReferenceProvider {
  public static final RequiredProvidersReference INSTANCE = new RequiredProvidersReference();

  private RequiredProvidersReference() {
  }

  @Override
  @RequiredReadAction
  public PsiReference[] getReferencesByElement(PsiElement element, ProcessingContext context) {
    if (!(element instanceof HCLStringLiteral literal)) return PsiReference.EMPTY_ARRAY;

    return new PsiReference[]{new HCLElementLazyReference<>(literal, false, (ref, incomplete, includeFake) -> {
      Module module = ExtensionsKt.getTerraformModule(literal);
      List<HCLProperty> requiredProviders = module.getDefinedRequiredProviders();
      if (requiredProviders != null) {
        for (HCLProperty requiredProvider : requiredProviders) {
          if (requiredProvider.getName().equals(literal.getUnquotedText())) {
            return List.<PsiElement>of(requiredProvider);
          }
        }
      }
      return Collections.<PsiElement>emptyList();
    })};
  }
}
