// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.test.patterns;

import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.pattern.PsiFilePattern;
import consulo.language.pattern.StandardPatterns;
import consulo.language.psi.PsiElement;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.patterns.HCLPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.test.TfTestConstantsKt;
import org.intellij.terraform.test.TfTestFileType;

public final class TfTestPsiPatterns {
  private TfTestPsiPatterns() {
  }

  public static final PsiFilePattern.Capture<HCLFile> TfTestFile = PlatformPatterns.psiFile(HCLFile.class)
    .withFileType(StandardPatterns.instanceOf(TfTestFileType.class));

  public static final PsiElementPattern.Capture<HCLBlock> TfRunBlock =
    TfPsiPatterns.createBlockPattern(TfTestConstantsKt.HCL_RUN_IDENTIFIER).withParent(TfTestFile);

  public static final PsiElementPattern.Capture<HCLBlock> TfMockProviderBlock =
    TfPsiPatterns.createBlockPattern(TfTestConstantsKt.HCL_MOCK_PROVIDER_IDENTIFIER).withParent(TfTestFile);

  public static final PsiElementPattern.Capture<HCLBlock> TfMockResourceBlock = TfPsiPatterns.createBlockPattern(TfTestConstantsKt.HCL_MOCK_RESOURCE_IDENTIFIER)
    .withParent(StandardPatterns.<PsiElement>or(TfTestFile, HCLPatterns.Object.withParent(TfMockProviderBlock)));

  public static final PsiElementPattern.Capture<HCLBlock> TfMockDataBlock = TfPsiPatterns.createBlockPattern(TfTestConstantsKt.HCL_MOCK_DATA_IDENTIFIER)
    .withParent(StandardPatterns.<PsiElement>or(TfTestFile, HCLPatterns.Object.withParent(TfMockProviderBlock)));

  public static final PsiElementPattern.Capture<HCLProperty> TfMockDefaultsProperty = TfPsiPatterns.propertyWithName(TfTestConstantsKt.HCL_DEFAULTS_IDENTIFIER)
    .withSuperParent(1, HCLObject.class)
    .withSuperParent(2, StandardPatterns.<HCLBlock>or(TfMockResourceBlock, TfMockDataBlock));

  public static final PsiElementPattern.Capture<HCLBlock> TfModuleBlock = TfPsiPatterns.createBlockPattern(Constants.HCL_MODULE_IDENTIFIER)
    .withParent(HCLPatterns.Object.withParent(TfRunBlock));

  public static final PsiElementPattern.Capture<HCLBlock> TfVariablesBlock = TfPsiPatterns.createBlockPattern(TfTestConstantsKt.HCL_VARIABLES_IDENTIFIER)
    .withParent(StandardPatterns.<PsiElement>or(TfTestFile, HCLPatterns.Object.withParent(TfRunBlock)));
}
