// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.stack.component;

import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.pattern.PsiFilePattern;
import consulo.language.pattern.StandardPatterns;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.patterns.HCLPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLProperty;

public final class TfComponentPsiPatterns {
  private TfComponentPsiPatterns() {
  }

  public static final PsiFilePattern.Capture<HCLFile> TfComponentFile = PlatformPatterns.psiFile(HCLFile.class)
    .withFileType(StandardPatterns.instanceOf(TfComponentFileType.class));

  public static final PsiElementPattern.Capture<HCLBlock> TfComponentRequiredProviders = TfPsiPatterns.createBlockPattern(Constants.HCL_TERRAFORM_REQUIRED_PROVIDERS)
    .withParent(TfComponentFile);

  public static final PsiElementPattern.Capture<HCLBlock> TfComponentBlock = TfPsiPatterns.createBlockPattern(Constants.HCL_COMPONENT_IDENTIFIER)
    .withParent(TfComponentFile);

  public static final PsiElementPattern.Capture<HCLBlock> TfStackBlock = TfPsiPatterns.createBlockPattern(Constants.HCL_STACK_IDENTIFIER)
    .withParent(TfComponentFile);

  public static final PsiElementPattern.Capture<HCLProperty> InputsPropertyBlock = TfPsiPatterns.propertyWithName(Constants.HCL_INPUTS_IDENTIFIER)
    .withParent(HCLPatterns.Object)
    .withSuperParent(2, StandardPatterns.<HCLBlock>or(TfComponentBlock, TfStackBlock));

  public static final PsiElementPattern.Capture<HCLProperty> ProvidersPropertyOfComponent = TfPsiPatterns.propertyWithName(Constants.HCL_PROVIDERS_IDENTIFIER)
    .withParent(HCLPatterns.Object)
    .withSuperParent(2, TfComponentBlock);

  public static final PsiElementPattern.Capture<HCLBlock> ConfigOfProvider = TfPsiPatterns.createBlockPattern(Constants.HCL_CONFIG_IDENTIFIER)
    .withParent(HCLPatterns.Object)
    .withSuperParent(2, TfPsiPatterns.createBlockPattern(Constants.HCL_PROVIDER_IDENTIFIER))
    .withSuperParent(3, TfComponentFile);
}
