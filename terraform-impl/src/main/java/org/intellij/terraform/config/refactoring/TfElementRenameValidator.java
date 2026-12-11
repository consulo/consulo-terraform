// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.refactoring;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.editor.refactoring.rename.RenameInputValidator;
import consulo.language.pattern.ElementPattern;
import consulo.language.pattern.StandardPatterns;
import consulo.language.psi.PsiElement;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;

import java.util.Locale;
import java.util.Set;

@ExtensionImpl
public class TfElementRenameValidator implements RenameInputValidator {
  private final Set<String> reservedKeywords = Set.of("source", "version", "providers", "count", "for_each", "lifecycle", "depends_on", "locals");

  @Override
  @SuppressWarnings("unchecked")
  public ElementPattern<? extends PsiElement> getPattern() {
    return StandardPatterns.<HCLBlock>or(
      TfPsiPatterns.ResourceRootBlock,
      TfPsiPatterns.DataSourceRootBlock,
      TfPsiPatterns.ModuleRootBlock,
      TfPsiPatterns.VariableRootBlock,
      TfPsiPatterns.OutputRootBlock
    );
  }

  @Override
  public boolean isInputValid(String name, PsiElement element, ProcessingContext context) {
    return getPattern().accepts(element) && isInputValid(name, element);
  }

  public boolean isInputValid(String name, PsiElement element) {
    if (TfPsiPatterns.VariableRootBlock.accepts(element)) {
      if (reservedKeywords.contains(HCLPsiUtil.stripQuotes(name).toLowerCase(Locale.getDefault()))) return false;
    }

    return TfElementRenameValidatorKt.isValidHclIdentifier(name);
  }
}
