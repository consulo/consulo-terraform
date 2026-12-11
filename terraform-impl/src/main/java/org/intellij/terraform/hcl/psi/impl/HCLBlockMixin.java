// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.content.scope.SearchScope;
import consulo.language.ast.ASTNode;
import consulo.language.psi.PsiElement;
import consulo.language.util.IncorrectOperationException;
import consulo.navigation.ItemPresentation;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.jspecify.annotations.Nullable;

@NullMarked
public abstract class HCLBlockMixin extends HCLValueWithReferencesMixin implements HCLBlock {
  public HCLBlockMixin(ASTNode node) {
    super(node);
  }

  @Override
  public abstract String getName();

  @Override
  public PsiElement getNameIdentifier() {
    HCLElement[] nameElements = getNameElements();
    return nameElements[nameElements.length - 1]; // Block always have at least one nameElement
  }

  @Override
  public int getTextOffset() {
    return getNameIdentifier().getTextOffset();
  }

  @Override
  public PsiElement setName(String name) throws IncorrectOperationException {
    // TODO: Should we change only nameIdentifier or other nameElement also?
    ElementChangeUtil.doNameReplacement(this, getNameIdentifier(), name, HCLElementTypes.IDENTIFIER);
    return this;
  }

  @Override
  public SearchScope getUseScope() {
    return ExtensionsKt.getTerraformSearchScope(this);
  }

  @Override
  public boolean isEquivalentTo(@Nullable PsiElement another) {
    return this == another || another == getNameIdentifier();
  }

  @Override
  public ItemPresentation getPresentation() {
    return HCLPsiImplUtilJ.getPresentation(this);
  }
}
