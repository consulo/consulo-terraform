// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.terragrunt.patterns;

import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern.Capture;
import consulo.language.pattern.PsiFilePattern;
import consulo.language.pattern.StandardPatterns;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.terragrunt.TerragruntConstantsKt;
import org.intellij.terraform.terragrunt.TerragruntFileType;
import org.intellij.terraform.terragrunt.TerragruntFileTypeKt;

public final class TerragruntPsiPatterns {
  private TerragruntPsiPatterns() {
  }

  public static final PsiFilePattern.Capture<HCLFile> TerragruntFile = PlatformPatterns.psiFile(HCLFile.class)
    .withFileType(StandardPatterns.instanceOf(TerragruntFileType.class));

  public static final PsiFilePattern.Capture<HCLFile> StackFile =
    TerragruntFile.withName(StandardPatterns.string().equalTo(TerragruntFileTypeKt.TERRAGRUNT_STACK_FILE));

  public static final Capture<HCLBlock> IncludeBlockPattern = getTerragruntRootBlockPattern(TerragruntConstantsKt.TERRAGRUNT_INCLUDE);
  public static final Capture<HCLBlock> DependencyBlockPattern = getTerragruntRootBlockPattern(TerragruntConstantsKt.TERRAGRUNT_DEPENDENCY);
  public static final Capture<HCLBlock> GenerateBlockPattern = getTerragruntRootBlockPattern(TerragruntConstantsKt.TERRAGRUNT_GENERATE);
  public static final Capture<HCLBlock> FeatureBlockPattern = getTerragruntRootBlockPattern(TerragruntConstantsKt.TERRAGRUNT_FEATURE);

  public static final Capture<HCLBlock> StackBlockPattern = getStackRootBlockPattern(Constants.HCL_STACK_IDENTIFIER);
  public static final Capture<HCLBlock> UnitBlockPattern = getStackRootBlockPattern(TerragruntConstantsKt.TERRAGRUNT_UNIT);

  public static Capture<HCLBlock> getTerragruntRootBlockPattern(String identifier) {
    return TfPsiPatterns.createBlockPattern(identifier)
      .withParent(TerragruntFile);
  }

  public static Capture<HCLBlock> getStackRootBlockPattern(String identifier) {
    return TfPsiPatterns.createBlockPattern(identifier)
      .withParent(StackFile);
  }
}
