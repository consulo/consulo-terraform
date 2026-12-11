// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.refactoring.RefactoringSupportProvider;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiNamedElement;
import org.intellij.terraform.hcl.HCLLanguage;

@ExtensionImpl
public class HCLRefactoringSupportProvider extends RefactoringSupportProvider {
  @Override
  public boolean isAvailable(PsiElement context) {
    return context instanceof HCLElement && context instanceof PsiNamedElement;
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
