// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import com.intellij.terraform.template.lexer.TerraformTemplateLexer;
import consulo.colorScheme.TextAttributesKey;
import consulo.language.ast.IElementType;
import consulo.language.lexer.Lexer;
import org.intellij.terraform.hil.HILSyntaxHighlighter;
import org.intellij.terraform.hil.psi.template.TftplTokenTypes;

class TerraformTemplateSyntaxHighlighter extends HILSyntaxHighlighter {
  @Override
  public TextAttributesKey[] getTokenHighlights(IElementType tokenType) {
    if (tokenType == TftplTokenTypes.DATA_LANGUAGE_TOKEN_UNPARSED) {
      return TextAttributesKey.EMPTY_ARRAY;
    }
    else {
      return pack(super.getTokenHighlights(tokenType), HILSyntaxHighlighter.TEMPLATE_BACKGROUND);
    }
  }

  @Override
  public Lexer getHighlightingLexer() {
    return new TerraformTemplateLexer();
  }
}
