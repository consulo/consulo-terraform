// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.stack.component;

import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern;
import org.intellij.terraform.hcl.patterns.HCLPatterns;
import org.intellij.terraform.hcl.psi.HCLIdentifier;

public final class TfComponentKeyPropertyRefProviderKt {
  private TfComponentKeyPropertyRefProviderKt() {
  }

  public static final PsiElementPattern.Capture<HCLIdentifier> KeyPropertyPattern = PlatformPatterns.psiElement(HCLIdentifier.class)
    .inFile(TfComponentPsiPatterns.TfComponentFile)
    .withParent(HCLPatterns.Property)
    .withSuperParent(2, HCLPatterns.Object)
    .withSuperParent(3, HCLPatterns.Property)
    .withSuperParent(5, HCLPatterns.Block);
}
