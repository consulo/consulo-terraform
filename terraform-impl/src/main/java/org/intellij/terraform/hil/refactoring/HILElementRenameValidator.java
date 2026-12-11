// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.refactoring;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.editor.refactoring.rename.RenameInputValidator;
import consulo.language.pattern.ElementPattern;
import consulo.language.psi.PsiElement;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.hil.HILElementTypes;
import org.intellij.terraform.hil.HILLexer;
import org.intellij.terraform.hil.psi.ILProperty;
import org.intellij.terraform.hil.psi.ILVariable;

import static consulo.language.pattern.PlatformPatterns.psiElement;
import static consulo.language.pattern.StandardPatterns.or;

@ExtensionImpl
public class HILElementRenameValidator implements RenameInputValidator {
  @Override
  public ElementPattern<? extends PsiElement> getPattern() {
    return or(
      psiElement(ILVariable.class),
      psiElement(ILProperty.class)
    );
  }

  private final HILLexer lexer = new HILLexer();

  @Override
  public boolean isInputValid(String name, PsiElement element, ProcessingContext context) {
    if (!getPattern().accepts(element)) return false;
    synchronized (lexer) {
      lexer.start(name);
      return lexer.getTokenEnd() == name.length() && HILElementTypes.ID == lexer.getTokenType();
    }
  }
}
