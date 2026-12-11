// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.stack.component;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReferenceBase;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.jspecify.annotations.Nullable;

import java.util.List;

class InputOrProviderReference extends PsiReferenceBase<HCLElement> {
  InputOrProviderReference(HCLElement element) {
    super(element);
  }

  @Override
  @RequiredReadAction
  public @Nullable PsiElement resolve() {
    HCLProperty property = PsiTreeUtil.getParentOfType(getElement(), HCLProperty.class, true);
    if (property == null) return null;
    String propertyName = property.getName();

    HCLProperty rootPropertyInBlock = PsiTreeUtil.getParentOfType(property, HCLProperty.class, true);
    if (rootPropertyInBlock == null) return null;
    HCLBlock rootBlock = PsiTreeUtil.getParentOfType(rootPropertyInBlock, HCLBlock.class, true);
    if (rootBlock == null) return null;
    Module module = Module.getAsModuleBlock(rootBlock);
    if (module == null) return null;

    if (TfComponentPsiPatterns.InputsPropertyBlock.accepts(rootPropertyInBlock)) {
      List<Variable> variables = module.findVariables(propertyName);
      return variables.isEmpty() ? null : variables.get(0).getDeclaration();
    }
    else if (TfComponentPsiPatterns.ProvidersPropertyOfComponent.accepts(rootPropertyInBlock)) {
      List<HCLProperty> providers = module.getDefinedRequiredProviders();
      if (providers == null) return null;
      for (HCLProperty provider : providers) {
        if (provider.getName().equals(propertyName)) return provider;
      }
      return null;
    }
    return null;
  }
}
