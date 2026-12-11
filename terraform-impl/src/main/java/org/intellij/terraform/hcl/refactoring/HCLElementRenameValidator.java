// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.refactoring;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.editor.refactoring.rename.RenameInputValidator;
import consulo.language.pattern.ElementPattern;
import consulo.language.pattern.StandardPatterns;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiNameIdentifierOwner;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.hcl.HCLLexer;
import org.intellij.terraform.hcl.HCLParserDefinitionKt;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;

import static consulo.language.pattern.PlatformPatterns.psiElement;

@ExtensionImpl
public class HCLElementRenameValidator implements RenameInputValidator {
  private final HCLLexer lexer = HCLParserDefinitionKt.createHclLexer();

  @Override
  @SuppressWarnings("unchecked")
  public ElementPattern<? extends PsiElement> getPattern() {
    return StandardPatterns.or(
      psiElement(HCLProperty.class),
      psiElement(HCLBlock.class),
      psiElement(HCLStringLiteral.class),
      psiElement(HCLIdentifier.class)
    );
  }

  @Override
  public boolean isInputValid(String name, PsiElement element, ProcessingContext context) {
    if (!getPattern().accepts(element)) return false;
    PsiElement identifier = element instanceof PsiNameIdentifierOwner owner ? owner.getNameIdentifier() : null;
    if (identifier == null) identifier = element;
    return isInputValid(name, identifier instanceof HCLStringLiteral);
  }

  public boolean isInputValid(String name, boolean isStringLiteral) {
    if (isStringLiteral) {
      if (!name.startsWith("'") && !name.startsWith("\"")) {
        name = "\"" + name;
      }
      if (!name.endsWith("'") && !name.endsWith("\"")) {
        name += "\"";
      }
    }
    synchronized (lexer) {
      lexer.start(name);
      return lexer.getTokenEnd() == name.length() && HCLTokenTypes.IDENTIFYING_LITERALS.contains(lexer.getTokenType());
    }
  }
}
