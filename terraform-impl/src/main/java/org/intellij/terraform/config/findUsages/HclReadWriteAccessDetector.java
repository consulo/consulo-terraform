// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.findUsages;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.editor.highlight.ReadWriteAccessDetector;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;

@ExtensionImpl
public class HclReadWriteAccessDetector extends ReadWriteAccessDetector {

  @Override
  public boolean isReadWriteAccessible(PsiElement element) {
    return element instanceof HCLBlock || isLocalValue(element);
  }

  @Override
  public boolean isDeclarationWriteAccess(PsiElement element) {
    return isLocalValue(element);
  }

  @Override
  public Access getReferenceAccess(PsiElement referencedElement, PsiReference reference) {
    return getExpressionAccess(reference.getElement());
  }

  @Override
  public Access getExpressionAccess(PsiElement expression) {
    if (expression instanceof HCLProperty || HCLPsiUtil.isPropertyKey(expression)) {
      return Access.Write;
    }
    return Access.Read;
  }

  private static boolean isLocalValue(PsiElement element) {
    HCLProperty property;
    if (element instanceof HCLProperty hclProperty) {
      property = hclProperty;
    }
    else if (HCLPsiUtil.isPropertyKey(element)) {
      property = (HCLProperty)element.getParent();
    }
    else {
      return false;
    }

    return TfPsiPatterns.LocalsVariable.accepts(property);
  }
}
