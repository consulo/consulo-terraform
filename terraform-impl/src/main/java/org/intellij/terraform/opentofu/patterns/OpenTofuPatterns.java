// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu.patterns;

import consulo.language.pattern.PatternCondition;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.psi.LeafPsiElement;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLSelectExpression;
import org.intellij.terraform.hcl.psi.common.SelectExpression;
import org.intellij.terraform.hil.patterns.HILPatterns;
import org.intellij.terraform.opentofu.OpenTofuConstants;

@SuppressWarnings({"rawtypes", "unchecked"})
public final class OpenTofuPatterns {
  private OpenTofuPatterns() {
  }

  public static final PsiElementPattern.Capture<HCLBlock> EncryptionBlock = TfPsiPatterns.createBlockPattern(OpenTofuConstants.TOFU_ENCRYPTION)
    .withSuperParent(2, TfPsiPatterns.TerraformRootBlock);

  public static final PsiElementPattern.Capture<HCLBlock> KeyProviderBlock = TfPsiPatterns.createBlockPattern(OpenTofuConstants.TOFU_KEY_PROVIDER)
    .withSuperParent(2, EncryptionBlock);

  public static final PsiElementPattern.Capture<HCLBlock> EncryptionMethodBlock = TfPsiPatterns.createBlockPattern(OpenTofuConstants.TOFU_ENCRYPTION_METHOD_BLOCK)
    .withSuperParent(2, EncryptionBlock);

  public static final PsiElementPattern.Capture<HCLProperty> EncryptionMethodKeysProperty = PlatformPatterns.psiElement(HCLProperty.class)
    .withSuperParent(2, EncryptionMethodBlock)
    .withName(OpenTofuConstants.TOFU_KEYS_PROPERTY);

  public static final PsiElementPattern.Capture<HCLIdentifier> EncryptionMethodKeysPropertyValue =
    PlatformPatterns.psiElement(HCLIdentifier.class)
      .withParent(HCLSelectExpression.class)
      .withSuperParent(2, EncryptionMethodKeysProperty);

  public static final PsiElementPattern.Capture<LeafPsiElement> EncryptionMethodKeysEmptyValue =
    PlatformPatterns.psiElement(LeafPsiElement.class)
      .withParent(HCLIdentifier.class)
      .withSuperParent(2, EncryptionMethodKeysProperty);

  public static final PsiElementPattern.Capture<HCLBlock> EncryptionStateBlock = TfPsiPatterns.createBlockPattern(OpenTofuConstants.TOFU_STATE_BLOCK)
    .withSuperParent(2, EncryptionBlock);

  public static final PsiElementPattern.Capture<HCLBlock> EncryptionPlanBlock = TfPsiPatterns.createBlockPattern(OpenTofuConstants.TOFU_PLAN_BLOCK)
    .withSuperParent(2, EncryptionBlock);

  public static final PsiElementPattern.Capture<HCLBlock> EncryptionFallbackMethodBlock = TfPsiPatterns.createBlockPattern(OpenTofuConstants.TOFU_FALLBACK_BLOCK)
    .andOr(
      PlatformPatterns.psiElement(HCLBlock.class).withSuperParent(2, EncryptionStateBlock),
      PlatformPatterns.psiElement(HCLBlock.class).withSuperParent(2, EncryptionPlanBlock)
    );

  public static final PsiElementPattern.Capture<HCLProperty> EncryptionMethodProperty = PlatformPatterns.psiElement(HCLProperty.class)
    .andOr(PlatformPatterns.psiElement(HCLProperty.class).withSuperParent(2, EncryptionStateBlock),
           PlatformPatterns.psiElement(HCLProperty.class).withSuperParent(2, EncryptionPlanBlock),
           PlatformPatterns.psiElement(HCLProperty.class).withSuperParent(2, EncryptionFallbackMethodBlock))
    .withName(OpenTofuConstants.TOFU_ENCRYPTION_METHOD_PROPERTY);

  public static final PsiElementPattern.Capture<HCLIdentifier> EncryptionMethodPropertyValue =
    PlatformPatterns.psiElement(HCLIdentifier.class)
      .withParent(HCLSelectExpression.class)
      .withSuperParent(2, EncryptionMethodProperty);

  public static final PsiElementPattern.Capture<LeafPsiElement> EncryptionMethodEmptyValue =
    PlatformPatterns.psiElement(LeafPsiElement.class)
      .withParent(HCLIdentifier.class)
      .withSuperParent(2, EncryptionMethodProperty);


  private static final PsiElementPattern.Capture IlseFromKeyProvider =
    HILPatterns.createExpressionPattern().with(HILPatterns.expressionScopeCondition(OpenTofuConstants.TOFU_KEY_PROVIDER));

  public static final PsiElementPattern.Capture<SelectExpression> IlseOpenTofuKeyProvider =
    PlatformPatterns.psiElement(SelectExpression.class)
      .with(new PatternCondition<SelectExpression>(" SE_Key_Provider()") {
        @Override
        public boolean accepts(SelectExpression t, ProcessingContext context) {
          if (!(t.getFrom() instanceof SelectExpression from)) return false;
          return IlseFromKeyProvider.accepts(from);
        }
      });

  private static final PsiElementPattern.Capture IlseFromEncryptionMethod =
    HILPatterns.createExpressionPattern().with(HILPatterns.expressionScopeCondition(OpenTofuConstants.TOFU_ENCRYPTION_METHOD_PROPERTY));

  public static final PsiElementPattern.Capture<SelectExpression> IlseOpenTofuEncryptionMethod =
    PlatformPatterns.psiElement(SelectExpression.class)
      .with(new PatternCondition<SelectExpression>(" SE_Encryption_Method()") {
        @Override
        public boolean accepts(SelectExpression t, ProcessingContext context) {
          if (!(t.getFrom() instanceof SelectExpression from)) return false;
          return IlseFromEncryptionMethod.accepts(from);
        }
      });
}
