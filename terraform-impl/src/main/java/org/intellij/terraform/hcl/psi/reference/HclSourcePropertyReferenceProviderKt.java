// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.reference;

import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;

public final class HclSourcePropertyReferenceProviderKt {
  private HclSourcePropertyReferenceProviderKt() {
  }

  public static final PsiElementPattern.Capture<HCLStringLiteral> HclSourceLiteralPattern =
    PlatformPatterns.psiElement(HCLStringLiteral.class)
      .withParent(TfPsiPatterns.propertyWithName(Constants.HCL_SOURCE_IDENTIFIER))
      .withSuperParent(2, HCLObject.class)
      .withSuperParent(3, HCLBlock.class);
}
