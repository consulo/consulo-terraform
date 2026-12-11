// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.psi;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.ast.TokenSet;
import consulo.language.pattern.PatternCondition;
import consulo.language.psi.PsiReferenceContributor;
import consulo.language.psi.PsiReferenceRegistrar;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.patterns.HCLPatterns;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.reference.HclSourcePropertyReferenceProvider;
import org.intellij.terraform.hcl.psi.reference.HclSourcePropertyReferenceProviderKt;

import static consulo.language.pattern.PlatformPatterns.psiElement;
import static org.intellij.terraform.config.patterns.TfPsiPatterns.DependsOnPattern;
import static org.intellij.terraform.config.patterns.TfPsiPatterns.TerraformConfigFile;
import static org.intellij.terraform.config.patterns.TfPsiPatterns.TerraformVariablesFile;

@ExtensionImpl
public class TfReferenceContributor extends PsiReferenceContributor {
  @Override
  public void registerReferenceProviders(PsiReferenceRegistrar registrar) {
    ResourceProviderReference.INSTANCE.registerTo(registrar, TfPsiPatterns.ResourceProviderProperty);

    // 'module' providers key/value
    ModuleProvidersReference.INSTANCE.registerTo(registrar, TfPsiPatterns.PropertyUnderModuleProviders);

    // 'depends_on' in resources, data sources, modules and outputs
    registrar.registerReferenceProvider(
      psiElement(HCLStringLiteral.class)
        .inFile(TerraformConfigFile)
        .withSuperParent(1, psiElement(HCLArray.class))
        .withSuperParent(2, DependsOnPattern), DependsOnReferenceProvider.INSTANCE);

    // Resolve variables usage in .tfvars
    registrar.registerReferenceProvider(
      psiElement(HCLIdentifier.class)
        .inFile(TerraformVariablesFile)
        .withParent(psiElement(HCLProperty.class)), VariableReferenceProvider.INSTANCE);
    registrar.registerReferenceProvider(
      psiElement().withElementType(TokenSet.create(HCLElementTypes.IDENTIFIER, HCLElementTypes.STRING_LITERAL))
        .inFile(TerraformVariablesFile)
        .withSuperParent(1, HCLProperty.class)
        .withSuperParent(2, HCLObject.class)
        .withSuperParent(3, HCLProperty.class), MapVariableIndexReferenceProvider.INSTANCE);

    // source property resolution
    registrar.registerReferenceProvider(HclSourcePropertyReferenceProviderKt.HclSourceLiteralPattern,
                                        HclSourcePropertyReferenceProvider.INSTANCE);

    // 'module' variable setter
    registrar.registerReferenceProvider(
      psiElement(HCLIdentifier.class)
        .inFile(TerraformConfigFile)
        .withParent(psiElement(HCLProperty.class).with(
          new PatternCondition<HCLProperty>("HCLProperty(!source)") {
            @Override
            public boolean accepts(HCLProperty t, ProcessingContext context) {
              return !"source".equals(t.getName());
            }
          })
        )
        .withSuperParent(3, TfPsiPatterns.ModuleRootBlock), ModuleVariableReferenceProvider.INSTANCE);

    //Documentation reference
    registrar.registerReferenceProvider(
      psiElement(HCLStringLiteral.class)
        .and(HCLPatterns.BlockTypeIdentifierLiteral)
        .inFile(TerraformConfigFile), WebDocumentationReferenceProvider.INSTANCE);

    // Documentation reference for provider-defined functions
    registrar.registerReferenceProvider(HCLPatterns.ProviderDefinedFunction, WebDocumentationReferenceProvider.INSTANCE);

    registrar.registerReferenceProvider(
      psiElement(HCLStringLiteral.class)
        .inFile(TerraformConfigFile)
        .withParent(TfPsiPatterns.ProviderRootBlock),
      RequiredProvidersReference.INSTANCE
    );
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
