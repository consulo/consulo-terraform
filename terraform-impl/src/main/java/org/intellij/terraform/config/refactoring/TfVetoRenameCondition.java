// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.refactoring;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.editor.refactoring.rename.VetoRenameCondition;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLProperty;

@ExtensionImpl
public class TfVetoRenameCondition implements VetoRenameCondition {
  @Override
  @RequiredReadAction
  public boolean isVetoed(PsiElement element) {
    PsiFile file = element.getContainingFile();
    if (file == null) return false;
    if (!UtilKt.isTfOrTofuPsiFile(file)) return false;
    return element instanceof HCLIdentifier identifier && isNotHclProperty(identifier);
  }

  private static boolean isNotHclProperty(HCLIdentifier element) {
    return !(element.getParent() instanceof HCLProperty);
  }
}
