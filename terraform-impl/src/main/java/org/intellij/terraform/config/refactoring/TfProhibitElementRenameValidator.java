// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.refactoring;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.editor.refactoring.rename.RenameInputValidator;
import consulo.language.pattern.ElementPattern;
import consulo.language.pattern.StandardPatterns;
import consulo.language.psi.PsiElement;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;

@ExtensionImpl
public class TfProhibitElementRenameValidator implements RenameInputValidator {
  @Override
  @SuppressWarnings("unchecked")
  public ElementPattern<? extends PsiElement> getPattern() {
    return StandardPatterns.<HCLBlock>or(
      TfPsiPatterns.TerraformRootBlock,
      TfPsiPatterns.ProviderRootBlock,
      TfPsiPatterns.LocalsRootBlock
    );
  }

  @Override
  public boolean isInputValid(String name, PsiElement element, ProcessingContext context) {
    return false;
  }
}
