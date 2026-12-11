// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.psi;

import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.jspecify.annotations.Nullable;

import static org.intellij.terraform.config.Constants.HCL_MODULE_IDENTIFIER;

public final class ModuleProvidersReference extends TfProviderReferenceBase {
  public static final ModuleProvidersReference INSTANCE = new ModuleProvidersReference();

  private ModuleProvidersReference() {
  }

  @Override
  public boolean isApplicable(PsiElement element) {
    return moduleBlock(element) != null;
  }

  @Override
  public @Nullable Module targetModule(PsiElement element) {
    HCLBlock block = moduleBlock(element);
    if (block == null) return null;
    if (HCLPsiUtil.isPartOfPropertyKey(element)) {
      return Module.getAsModuleBlock(block);
    }
    return element instanceof HCLElement hclElement ? ExtensionsKt.getTerraformModule(hclElement) : null;
  }

  private static @Nullable HCLBlock moduleBlock(PsiElement element) {
    HCLProperty property = PsiTreeUtil.getParentOfType(element, HCLProperty.class);
    if (property == null) return null;
    HCLBlock block = PsiTreeUtil.getParentOfType(property, HCLBlock.class);
    while (block != null) {
      if (HCL_MODULE_IDENTIFIER.equals(UtilKt.getNameElementUnquoted(block, 0))) {
        return block;
      }
      block = PsiTreeUtil.getParentOfType(block, HCLBlock.class);
    }
    return null;
  }
}
