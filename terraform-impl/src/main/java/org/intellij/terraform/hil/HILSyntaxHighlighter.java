// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

import consulo.codeEditor.DefaultLanguageHighlighterColors;
import consulo.codeEditor.HighlighterColors;
import consulo.colorScheme.TextAttributesKey;
import consulo.language.ast.IElementType;
import consulo.language.ast.StringEscapesTokenTypes;
import consulo.language.ast.TokenType;
import consulo.language.editor.highlight.SyntaxHighlighterBase;
import consulo.language.lexer.LayeredLexer;
import consulo.language.lexer.Lexer;
import consulo.language.lexer.StringLiteralLexer;
import org.intellij.terraform.hcl.HCLSyntaxHighlighter;

import static org.intellij.terraform.hil.HILElementTypes.*;

public class HILSyntaxHighlighter extends SyntaxHighlighterBase {
  public static final TextAttributesKey TEMPLATE_BACKGROUND =
    TextAttributesKey.createTextAttributesKey("TERRAFORM_TEMPLATE_BACKGROUND", DefaultLanguageHighlighterColors.TEMPLATE_LANGUAGE_COLOR);

  public static final TextAttributesKey TIL_PARENS = TextAttributesKey.createTextAttributesKey("TIL.PARENS", DefaultLanguageHighlighterColors.PARENTHESES);
  public static final TextAttributesKey TIL_BRACES = TextAttributesKey.createTextAttributesKey("TIL.BRACES", DefaultLanguageHighlighterColors.BRACES);
  public static final TextAttributesKey TIL_BRACKETS = TextAttributesKey.createTextAttributesKey("TIL.BRACKETS", DefaultLanguageHighlighterColors.BRACKETS);
  public static final TextAttributesKey TIL_COMMA = TextAttributesKey.createTextAttributesKey("TIL.COMMA", DefaultLanguageHighlighterColors.COMMA);
  public static final TextAttributesKey TIL_DOT = TextAttributesKey.createTextAttributesKey("TIL.DOT", DefaultLanguageHighlighterColors.DOT);
  public static final TextAttributesKey TIL_OPERATOR = TextAttributesKey.createTextAttributesKey("TIL.OPERATOR", DefaultLanguageHighlighterColors.OPERATION_SIGN);
  public static final TextAttributesKey TIL_NUMBER = TextAttributesKey.createTextAttributesKey("TIL.NUMBER", DefaultLanguageHighlighterColors.NUMBER);
  public static final TextAttributesKey TIL_STRING = TextAttributesKey.createTextAttributesKey("TIL.STRING", DefaultLanguageHighlighterColors.STRING);
  public static final TextAttributesKey TIL_KEYWORD = TextAttributesKey.createTextAttributesKey("TIL.KEYWORD", DefaultLanguageHighlighterColors.KEYWORD);

  // Artificial element type
  public static final TextAttributesKey TIL_IDENTIFIER = TextAttributesKey.createTextAttributesKey("TIL.IDENTIFIER", DefaultLanguageHighlighterColors.IDENTIFIER);

  // Added by annotators
  public static final TextAttributesKey TIL_PREDEFINED_SCOPE =
    TextAttributesKey.createTextAttributesKey("TIL.PREDEFINED_SCOPE", DefaultLanguageHighlighterColors.PREDEFINED_SYMBOL);
  public static final TextAttributesKey TIL_RESOURCE_TYPE_REFERENCE =
    TextAttributesKey.createTextAttributesKey("TIL.RESOURCE_TYPE_REFERENCE", HCLSyntaxHighlighter.HCL_BLOCK_SECOND_TYPE_KEY);
  public static final TextAttributesKey TIL_RESOURCE_INSTANCE_REFERENCE =
    TextAttributesKey.createTextAttributesKey("TIL.RESOURCE_INSTANCE_REFERENCE", HCLSyntaxHighlighter.HCL_BLOCK_NAME_KEY);
  public static final TextAttributesKey TIL_PROPERTY_REFERENCE =
    TextAttributesKey.createTextAttributesKey("TIL.PROPERTY_REFERENCE", HCLSyntaxHighlighter.HCL_PROPERTY_KEY);

  // String escapes
  public static final TextAttributesKey TIL_VALID_ESCAPE =
    TextAttributesKey.createTextAttributesKey("TIL.VALID_ESCAPE", DefaultLanguageHighlighterColors.VALID_STRING_ESCAPE);
  public static final TextAttributesKey TIL_INVALID_ESCAPE =
    TextAttributesKey.createTextAttributesKey("TIL.INVALID_ESCAPE", DefaultLanguageHighlighterColors.INVALID_STRING_ESCAPE);

  @Override
  public TextAttributesKey[] getTokenHighlights(IElementType tokenType) {
    if (tokenType == COMMA) return pack(TIL_COMMA);
    if (tokenType == OP_DOT) return pack(TIL_DOT);
    if (tokenType == DOUBLE_QUOTED_STRING) return pack(TIL_STRING);
    if (tokenType == NUMBER) return pack(TIL_NUMBER);
    if (tokenType == ID) return pack(TIL_IDENTIFIER);
    if (tokenType == FOR_KEYWORD || tokenType == IN_KEYWORD || tokenType == ENDFOR_KEYWORD ||
        tokenType == IF_KEYWORD || tokenType == ELSE_KEYWORD || tokenType == ENDIF_KEYWORD) {
      return pack(TIL_KEYWORD);
    }
    if (HILTokenTypes.TIL_BRACES.contains(tokenType)) return pack(TIL_BRACES);
    if (HILTokenTypes.TIL_BRACKETS.contains(tokenType)) return pack(TIL_BRACKETS);
    if (HILTokenTypes.TIL_PARENS.contains(tokenType)) return pack(TIL_PARENS);
    if (HILTokenTypes.IL_ALL_OPERATORS.contains(tokenType)) return pack(TIL_OPERATOR);
    if (HILTokenTypes.TIL_KEYWORDS.contains(tokenType)) return pack(TIL_KEYWORD);

    if (tokenType == TokenType.BAD_CHARACTER) return pack(HighlighterColors.BAD_CHARACTER);
    if (tokenType == StringEscapesTokenTypes.VALID_STRING_ESCAPE_TOKEN) return pack(TIL_VALID_ESCAPE);
    if (tokenType == StringEscapesTokenTypes.INVALID_CHARACTER_ESCAPE_TOKEN ||
        tokenType == StringEscapesTokenTypes.INVALID_UNICODE_ESCAPE_TOKEN) {
      return pack(TIL_INVALID_ESCAPE);
    }
    return TextAttributesKey.EMPTY_ARRAY;
  }

  @Override
  public Lexer getHighlightingLexer() {
    LayeredLexer layeredLexer = new LayeredLexer(new HILLexer());
    layeredLexer.registerSelfStoppingLayer(new StringLiteralLexer('"', DOUBLE_QUOTED_STRING, false, "/", false, false),
                                           new IElementType[]{DOUBLE_QUOTED_STRING}, IElementType.EMPTY_ARRAY);
    return layeredLexer;
  }
}
