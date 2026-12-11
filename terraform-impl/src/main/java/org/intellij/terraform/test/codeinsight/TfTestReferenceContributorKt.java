// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.test.codeinsight;

import consulo.language.pattern.PsiElementPattern;
import org.intellij.terraform.hcl.patterns.HCLPatterns;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.test.patterns.TfTestPsiPatterns;

import static consulo.language.pattern.PlatformPatterns.psiElement;

public final class TfTestReferenceContributorKt {
  private TfTestReferenceContributorKt() {
  }

  public static final PsiElementPattern.Capture<HCLIdentifier> TfTestVariableIdentifier = psiElement(HCLIdentifier.class)
    .inFile(TfTestPsiPatterns.TfTestFile)
    .withParent(HCLPatterns.Property)
    .withSuperParent(2, HCLPatterns.Object)
    .withSuperParent(3, TfTestPsiPatterns.TfVariablesBlock);
}
