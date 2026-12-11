// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.psi.PsiReferenceContributor;
import consulo.language.psi.PsiReferenceRegistrar;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hil.HILLanguage;
import org.intellij.terraform.hil.patterns.HILPatterns;

import static consulo.language.pattern.PlatformPatterns.or;
import static consulo.language.pattern.PlatformPatterns.psiElement;

/**
 * Registered for HIL; {@link HCLILReferenceContributor} registers the same providers for HCL.
 */
@ExtensionImpl
public class ILReferenceContributor extends PsiReferenceContributor {
  @Override
  public void registerReferenceProviders(PsiReferenceRegistrar registrar) {
    registrar.registerReferenceProvider(
      psiElement(Identifier.class).withParent(HILPatterns.IlseFromKnownScope), ILSelectFromScopeReferenceProvider.INSTANCE);

    registrar.registerReferenceProvider(
      psiElement(Identifier.class).withParent(HILPatterns.IlseNotFromKnownScope), ILSelectFromSomethingReferenceProvider.INSTANCE);

    registrar.registerReferenceProvider(
      psiElement(Identifier.class).withParent(HILPatterns.IlseFromKnownScope), ILScopeReferenceProvider.INSTANCE);

    // ForExpression variable
    registrar.registerReferenceProvider(
      psiElement(Identifier.class).and(HILPatterns.InsideForExpressionBody), new ForVariableReferenceProvider2());

    // 'dynamic' 'content' block reference
    registrar.registerReferenceProvider(
      UtilKt.withHCLHost(psiElement(Identifier.class).with(HILPatterns.IsSeFromCondition),
                         psiElement().inside(TfPsiPatterns.DynamicBlock)),
      DynamicBlockVariableReferenceProvider.INSTANCE);

    // 'each' in resource or data source
    registrar.registerReferenceProvider(
      UtilKt.withHCLHost(psiElement(Identifier.class)
                           .withText("each")
                           .with(HILPatterns.IsSeFromCondition),
                         psiElement().inside(true, or(
                           TfPsiPatterns.ResourceRootBlock, TfPsiPatterns.DataSourceRootBlock, TfPsiPatterns.ModuleRootBlock))
      ), ResourceEachVariableReferenceProvider.INSTANCE);
  }

  @Override
  public Language getLanguage() {
    return HILLanguage.INSTANCE;
  }
}
