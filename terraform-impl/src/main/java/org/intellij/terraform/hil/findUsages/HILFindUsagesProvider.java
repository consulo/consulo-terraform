// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.findUsages;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.cacheBuilder.WordsScanner;
import consulo.language.findUsage.FindUsagesProvider;
import consulo.language.psi.NavigatablePsiElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiNamedElement;
import org.intellij.terraform.hil.HILLanguage;
import org.intellij.terraform.hil.HILLexer;
import org.intellij.terraform.hil.psi.ILProperty;
import org.intellij.terraform.hil.psi.ILVariable;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class HILFindUsagesProvider implements FindUsagesProvider {
  @Override
  public WordsScanner getWordsScanner() {
    return new HILWordsScanner(new HILLexer());
  }

  @Override
  public boolean canFindUsagesFor(PsiElement psiElement) {
    return psiElement instanceof ILVariable || psiElement instanceof ILProperty;
  }

  @Override
  public @Nullable String getHelpId(PsiElement psiElement) {
    return null;
  }

  @Override
  public String getType(PsiElement element) {
    if (element instanceof ILVariable) {
      return "hil.variable";
    }
    if (element instanceof ILProperty) {
      return "hil.property";
    }
    return "";
  }

  @Override
  public String getDescriptiveName(PsiElement element) {
    String name;
    if (element instanceof PsiNamedElement namedElement) {
      name = namedElement.getName();
    }
    else if (element instanceof NavigatablePsiElement navigatablePsiElement) {
      name = navigatablePsiElement.getName();
    }
    else {
      name = null;
    }
    return name != null ? name : "<Not An PsiNamedElement/NavigatablePsiElement " + element.getNode().getElementType() + ">";
  }

  @Override
  public String getNodeText(PsiElement element, boolean useFullName) {
    return getDescriptiveName(element);
  }

  @Override
  public Language getLanguage() {
    return HILLanguage.INSTANCE;
  }
}
