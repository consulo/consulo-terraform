// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl;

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

public class HCLSyntaxHighlighter extends SyntaxHighlighterBase {
  public static final TextAttributesKey HCL_BRACKETS =
    TextAttributesKey.createTextAttributesKey("HCL.BRACKETS", DefaultLanguageHighlighterColors.BRACKETS);
  public static final TextAttributesKey HCL_BRACES =
    TextAttributesKey.createTextAttributesKey("HCL.BRACES", DefaultLanguageHighlighterColors.BRACES);
  public static final TextAttributesKey HCL_COMMA =
    TextAttributesKey.createTextAttributesKey("HCL.COMMA", DefaultLanguageHighlighterColors.COMMA);
  public static final TextAttributesKey HCL_OPERATION_SIGN =
    TextAttributesKey.createTextAttributesKey("HCL.OPERATION_SIGN", DefaultLanguageHighlighterColors.OPERATION_SIGN);
  public static final TextAttributesKey HCL_NUMBER =
    TextAttributesKey.createTextAttributesKey("HCL.NUMBER", DefaultLanguageHighlighterColors.NUMBER);
  public static final TextAttributesKey HCL_STRING =
    TextAttributesKey.createTextAttributesKey("HCL.STRING", DefaultLanguageHighlighterColors.STRING);
  public static final TextAttributesKey HCL_KEYWORD =
    TextAttributesKey.createTextAttributesKey("HCL.KEYWORD", DefaultLanguageHighlighterColors.KEYWORD);
  public static final TextAttributesKey HCL_LINE_COMMENT =
    TextAttributesKey.createTextAttributesKey("HCL.LINE_COMMENT", DefaultLanguageHighlighterColors.LINE_COMMENT);
  public static final TextAttributesKey HCL_BLOCK_COMMENT =
    TextAttributesKey.createTextAttributesKey("HCL.BLOCK_COMMENT", DefaultLanguageHighlighterColors.BLOCK_COMMENT);

  // Artificial element type
  public static final TextAttributesKey HCL_IDENTIFIER =
    TextAttributesKey.createTextAttributesKey("HCL.IDENTIFIER", DefaultLanguageHighlighterColors.IDENTIFIER);

  // Added by annotators
  public static final TextAttributesKey HCL_PROPERTY_KEY =
    TextAttributesKey.createTextAttributesKey("HCL.PROPERTY_KEY", DefaultLanguageHighlighterColors.INSTANCE_FIELD);
  public static final TextAttributesKey HCL_BLOCK_FIRST_TYPE_KEY =
    TextAttributesKey.createTextAttributesKey("HCL.BLOCK_FIRST_TYPE_KEY", DefaultLanguageHighlighterColors.KEYWORD);
  public static final TextAttributesKey HCL_BLOCK_SECOND_TYPE_KEY =
    TextAttributesKey.createTextAttributesKey("HCL.BLOCK_SECOND_TYPE_KEY", DefaultLanguageHighlighterColors.CLASS_REFERENCE);
  public static final TextAttributesKey HCL_BLOCK_OTHER_TYPES_KEY =
    TextAttributesKey.createTextAttributesKey("HCL.BLOCK_TYPES_KEY", DefaultLanguageHighlighterColors.CLASS_REFERENCE);
  public static final TextAttributesKey HCL_BLOCK_NAME_KEY =
    TextAttributesKey.createTextAttributesKey("HCL.BLOCK_NAME_KEY", DefaultLanguageHighlighterColors.CLASS_NAME);
  public static final TextAttributesKey HCL_BLOCK_ONLY_NAME_KEY =
    TextAttributesKey.createTextAttributesKey("HCL.BLOCK_ONLY_NAME_KEY", HCL_BLOCK_FIRST_TYPE_KEY);

  // String escapes
  public static final TextAttributesKey HCL_VALID_ESCAPE =
    TextAttributesKey.createTextAttributesKey("HCL.VALID_ESCAPE", DefaultLanguageHighlighterColors.VALID_STRING_ESCAPE);
  public static final TextAttributesKey HCL_INVALID_ESCAPE =
    TextAttributesKey.createTextAttributesKey("HCL.INVALID_ESCAPE", DefaultLanguageHighlighterColors.INVALID_STRING_ESCAPE);

  private final HCLLexer lexer;

  public HCLSyntaxHighlighter(HCLLexer lexer) {
    this.lexer = lexer;
  }

  public HCLLexer getLexer() {
    return lexer;
  }

  @Override
  public TextAttributesKey[] getTokenHighlights(IElementType tokenType) {
    if (tokenType == HCLElementTypes.L_CURLY || tokenType == HCLElementTypes.R_CURLY) return pack(HCL_BRACES);
    if (tokenType == HCLElementTypes.L_BRACKET || tokenType == HCLElementTypes.R_BRACKET) return pack(HCL_BRACKETS);
    if (tokenType == HCLElementTypes.COMMA) return pack(HCL_COMMA);
    if (tokenType == HCLElementTypes.EQUALS) return pack(HCL_OPERATION_SIGN);
    if (tokenType == HCLElementTypes.DOUBLE_QUOTED_STRING || tokenType == HCLElementTypes.SINGLE_QUOTED_STRING) return pack(HCL_STRING);
    if (tokenType == HCLElementTypes.NUMBER) return pack(HCL_NUMBER);
    if (tokenType == HCLElementTypes.TRUE || tokenType == HCLElementTypes.FALSE || tokenType == HCLElementTypes.NULL) return pack(HCL_KEYWORD);
    if (tokenType == HCLElementTypes.LINE_C_COMMENT || tokenType == HCLElementTypes.LINE_HASH_COMMENT) return pack(HCL_LINE_COMMENT);
    if (tokenType == HCLElementTypes.BLOCK_COMMENT) return pack(HCL_BLOCK_COMMENT);
    if (tokenType == HCLElementTypes.ID) return pack(HCL_IDENTIFIER);

    if (tokenType == TokenType.BAD_CHARACTER) return pack(HighlighterColors.BAD_CHARACTER);
    if (tokenType == StringEscapesTokenTypes.VALID_STRING_ESCAPE_TOKEN) return pack(HCL_VALID_ESCAPE);
    if (tokenType == StringEscapesTokenTypes.INVALID_CHARACTER_ESCAPE_TOKEN ||
        tokenType == StringEscapesTokenTypes.INVALID_UNICODE_ESCAPE_TOKEN) {
      return pack(HCL_INVALID_ESCAPE);
    }
    return TextAttributesKey.EMPTY_ARRAY;
  }

  @Override
  public Lexer getHighlightingLexer() {
    LayeredLexer layeredLexer = new LayeredLexer(lexer);

    // TODO: Use custom StringLiteralLexer with \X, \U support
    layeredLexer.registerSelfStoppingLayer(new StringLiteralLexer('\"', HCLElementTypes.DOUBLE_QUOTED_STRING, false, "/vaUX", true, false),
                                           new IElementType[]{HCLElementTypes.DOUBLE_QUOTED_STRING}, IElementType.EMPTY_ARRAY);
    layeredLexer.registerSelfStoppingLayer(new StringLiteralLexer('\'', HCLElementTypes.SINGLE_QUOTED_STRING, false, "/vaUX", true, false),
                                           new IElementType[]{HCLElementTypes.SINGLE_QUOTED_STRING}, IElementType.EMPTY_ARRAY);
    return layeredLexer;
  }
}
