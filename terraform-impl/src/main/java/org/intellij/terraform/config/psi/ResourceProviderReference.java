// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.psi;

import consulo.language.psi.PsiElement;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLSelectExpression;
import org.jspecify.annotations.Nullable;

public final class ResourceProviderReference extends TfProviderReferenceBase {
  public static final ResourceProviderReference INSTANCE = new ResourceProviderReference();

  private ResourceProviderReference() {
  }

  @Override
  public boolean isApplicable(PsiElement element) {
    return element.getParent() instanceof HCLSelectExpression || HCLPsiUtil.isPropertyValue(element);
  }

  @Override
  public @Nullable Module targetModule(PsiElement element) {
    return element instanceof HCLElement hclElement ? ExtensionsKt.getTerraformModule(hclElement) : null;
  }
}
