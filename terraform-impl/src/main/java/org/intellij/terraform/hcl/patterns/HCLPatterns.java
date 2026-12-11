// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.patterns;

import consulo.language.pattern.ElementPattern;
import consulo.language.pattern.PatternCondition;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiWhiteSpace;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLSelectExpression;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.HCLValue;
import org.intellij.terraform.hcl.psi.UtilKt;

import java.util.Objects;
import java.util.Set;

public final class HCLPatterns {
  private HCLPatterns() {
  }

  public static final PsiElementPattern.Capture<PsiWhiteSpace> WhiteSpace = PlatformPatterns.psiElement(PsiWhiteSpace.class);

  public static final PsiElementPattern.Capture<HCLIdentifier> Identifier = PlatformPatterns.psiElement(HCLIdentifier.class);
  public static final PsiElementPattern.Capture<HCLStringLiteral> Literal = PlatformPatterns.psiElement(HCLStringLiteral.class);

  public static final PsiElementPattern.Capture<HCLFile> File = PlatformPatterns.psiElement(HCLFile.class);

  public static final PsiElementPattern.Capture<HCLBlock> Block = PlatformPatterns.psiElement(HCLBlock.class);
  public static final PsiElementPattern.Capture<HCLProperty> Property = PlatformPatterns.psiElement(HCLProperty.class);
  public static final PsiElementPattern.Capture<HCLObject> Object = PlatformPatterns.psiElement(HCLObject.class);

  public static final PsiElementPattern.Capture<HCLArray> Array = PlatformPatterns.psiElement(HCLArray.class);

  public static final PsiElementPattern.Capture<HCLSelectExpression> SelectExpression =
    PlatformPatterns.psiElement(HCLSelectExpression.class);

  public static final ElementPattern<HCLValue> IdentifierOrStringLiteral = PlatformPatterns.<HCLValue>or(Identifier, Literal);
  public static final ElementPattern<PsiElement> IdentifierOrStringLiteralOrSimple =
    PlatformPatterns.<PsiElement>or(IdentifierOrStringLiteral, PlatformPatterns.psiElement().withElementType(HCLTokenTypes.IDENTIFYING_LITERALS));

  public static final PsiElementPattern.Capture<HCLStringLiteral> BlockTypeIdentifierLiteral =
    PlatformPatterns.psiElement(HCLStringLiteral.class)
      .withParent(Block)
      .with(new PatternCondition<HCLStringLiteral>("resource/data block type identifier") {
        @Override
        public boolean accepts(HCLStringLiteral literal, ProcessingContext context) {
          Set<String> validIdentifiers = Set.of(Constants.HCL_RESOURCE_IDENTIFIER, Constants.HCL_DATASOURCE_IDENTIFIER);
          String stripped = HCLPsiUtil.stripQuotes(literal.getText());
          HCLBlock block = PsiTreeUtil.getParentOfType(literal, HCLBlock.class, false);
          while (block != null) {
            String type = UtilKt.getNameElementUnquoted(block, 0);
            if (type != null && validIdentifiers.contains(type) && Objects.equals(UtilKt.getNameElementUnquoted(block, 1), stripped)) {
              return true;
            }
            block = PsiTreeUtil.getParentOfType(block, HCLBlock.class, true);
          }
          return false;
        }
      });

  public static final PsiElementPattern.Capture<PsiElement> ProviderDefinedFunction = PlatformPatterns.psiElement(PsiElement.class)
    .inFile(File).with(
      new PatternCondition<PsiElement>("function name in providerDefinedFunction") {
        @Override
        public boolean accepts(PsiElement identifier, ProcessingContext context) {
          PsiElement parent = identifier.getParent();
          if (!(parent instanceof org.intellij.terraform.hcl.psi.common.ProviderDefinedFunction<?> function)) return false;

          return function.getFunction() == identifier;
        }
      }
    );

  public static final ElementPattern<PsiElement> FileOrBlock = PlatformPatterns.<PsiElement>or(File, Block);
  public static final ElementPattern<PsiElement> PropertyOrBlock = PlatformPatterns.<PsiElement>or(Property, Block);
}
