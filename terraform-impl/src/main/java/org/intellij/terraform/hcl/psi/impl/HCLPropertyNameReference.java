// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.document.util.TextRange;
import consulo.language.psi.ElementManipulators;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.util.IncorrectOperationException;
import consulo.util.collection.ArrayUtil;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLProperty;

/**
 * @author Mikhail Golubev
 */
@NullMarked
public class HCLPropertyNameReference implements PsiReference {
  private final HCLProperty myProperty;

  public HCLPropertyNameReference(HCLProperty myProperty) {
    this.myProperty = myProperty;
  }

  @Override
  public PsiElement getElement() {
    return myProperty;
  }

  @Override
  public TextRange getRangeInElement() {
    HCLExpression nameElement = myProperty.getNameElement();
    // Either value of string with quotes stripped or element's text as is
    return ElementManipulators.getValueTextRange(nameElement);
  }

  @Override
  public PsiElement resolve() {
    return myProperty;
  }

  @Override
  public String getCanonicalText() {
    return myProperty.getName();
  }

  @Override
  public PsiElement handleElementRename(String newElementName) throws IncorrectOperationException {
    return myProperty.setName(newElementName);
  }

  @Override
  public PsiElement bindToElement(PsiElement element) throws IncorrectOperationException {
    // binding is not supported (the original implementation returns null)
    throw new IncorrectOperationException("bindToElement is not supported");
  }

  @Override
  public boolean isReferenceTo(PsiElement element) {
    if (!(element instanceof HCLProperty property)) {
      return false;
    }
    // May reference to the property with the same name for compatibility with JavaScript JSON support
    PsiElement selfResolve = resolve();
    return property.getName().equals(getCanonicalText()) && selfResolve != element;
  }

  @Override
  public Object[] getVariants() {
    return ArrayUtil.EMPTY_OBJECT_ARRAY;
  }

  @Override
  public boolean isSoft() {
    return true;
  }
}
