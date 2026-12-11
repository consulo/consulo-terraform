// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.psi;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.pattern.StandardPatterns;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.psi.PsiReferenceRegistrar;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.hcl.patterns.HCLPatterns;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLIndexSelectExpression;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLSelectExpression;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.LiteralExpression;
import org.intellij.terraform.hil.psi.HCLElementLazyReference;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static consulo.language.pattern.PlatformPatterns.psiElement;
import static org.intellij.terraform.config.patterns.TfPsiPatterns.TerraformConfigFile;

public abstract class TfProviderReferenceBase extends PsiReferenceProvider {
  @Override
  @RequiredReadAction
  public PsiReference[] getReferencesByElement(PsiElement element, ProcessingContext context) {
    if (!(element instanceof HCLIdentifier) && !(element instanceof HCLStringLiteral)) {
      return PsiReference.EMPTY_ARRAY;
    }

    PsiElement parent = element.getParent();
    // aliased form `type.alias`: keep the reference on the alias part only (ignore `type.alias[0]` index access)
    if (parent instanceof HCLSelectExpression select && (select instanceof HCLIndexSelectExpression || select.getField() != element)) {
      return PsiReference.EMPTY_ARRAY;
    }

    if (!isApplicable(element)) return PsiReference.EMPTY_ARRAY;

    return new PsiReference[]{new HCLElementLazyReference<>(element, false, (ref, incomplete, includeFake) -> {
      Module module = targetModule(element);
      if (module == null) return Collections.<PsiElement>emptyList();
      if (incomplete) {
        return new ArrayList<PsiElement>(module.getProviderDeclarations());
      }
      String text = getElementText(element);
      return text != null ? new ArrayList<PsiElement>(module.findProviderDeclarations(text)) : Collections.<PsiElement>emptyList();
    })};
  }

  public abstract boolean isApplicable(PsiElement element);

  public abstract @Nullable Module targetModule(PsiElement element);

  /**
   * The full `type.alias` text for the aliased form, otherwise the identifier/literal text.
   */
  @RequiredReadAction
  private static @Nullable String getElementText(PsiElement element) {
    PsiElement parent = element.getParent();
    if (parent instanceof HCLSelectExpression && !(parent instanceof HCLIndexSelectExpression)) return parent.getText();
    if (element instanceof LiteralExpression literal) return literal.getUnquotedText();
    if (element instanceof Identifier identifier) return identifier.getName();
    return null;
  }

  @SuppressWarnings("unchecked")
  public void registerTo(PsiReferenceRegistrar registrar, PsiElementPattern.Capture<HCLProperty> providerPropertyPattern) {
    registrar.registerReferenceProvider(
      psiElement()
        .and(StandardPatterns.or(HCLPatterns.Identifier, HCLPatterns.Literal))
        .inFile(TerraformConfigFile)
        .withParent(providerPropertyPattern), this);

    registrar.registerReferenceProvider(
      psiElement()
        .and(StandardPatterns.or(HCLPatterns.Identifier, HCLPatterns.Literal))
        .inFile(TerraformConfigFile)
        .withParent(HCLPatterns.SelectExpression)
        .withSuperParent(2, providerPropertyPattern), this);
  }
}
