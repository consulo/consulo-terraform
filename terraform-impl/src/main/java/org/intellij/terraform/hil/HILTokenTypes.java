// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

import consulo.language.ast.IFileElementType;
import consulo.language.ast.TokenSet;

import static org.intellij.terraform.hil.HILElementTypes.*;

public final class HILTokenTypes {
  static {
    assert OP_PLUS != null;
  }

  private static final TokenSet IL_BINARY_OPERATORS = TokenSet.create(
    OP_PLUS, OP_MINUS, OP_MUL, OP_DIV, OP_MOD,
    OP_EQUAL, OP_NOT_EQUAL,
    OP_LESS, OP_GREATER, OP_LESS_OR_EQUAL, OP_GREATER_OR_EQUAL,
    OP_AND_AND, OP_OR_OR
  );

  public static final TokenSet IL_UNARY_OPERATORS = TokenSet.create(
    OP_PLUS, OP_MINUS, OP_NOT
  );

  public static final TokenSet IL_CONTROL_STRUCTURE_END_KEYWORDS = TokenSet.create(
    ENDFOR_KEYWORD, ELSE_KEYWORD, ENDIF_KEYWORD
  );

  public static final TokenSet IL_CONTROL_STRUCTURE_START_KEYWORDS = TokenSet.create(
    FOR_KEYWORD, IF_KEYWORD
  );

  private static final TokenSet IL_TERNARY_OPERATOR_TOKENS = TokenSet.create(
    OP_QUEST, OP_COLON
  );

  public static final TokenSet IL_ALL_OPERATORS = TokenSet.orSet(IL_UNARY_OPERATORS, IL_BINARY_OPERATORS, IL_TERNARY_OPERATOR_TOKENS);

  public static final TokenSet STRING_LITERALS = TokenSet.create(DOUBLE_QUOTED_STRING);

  public static final IFileElementType FILE = new IFileElementType(HILLanguage.INSTANCE);

  public static final TokenSet TIL_BRACES = TokenSet.create(INTERPOLATION_START, TEMPLATE_START, L_CURLY, R_CURLY);
  public static final TokenSet TIL_BRACKETS = TokenSet.create(L_BRACKET, R_BRACKET);
  public static final TokenSet TIL_PARENS = TokenSet.create(L_PAREN, R_PAREN);
  public static final TokenSet TIL_KEYWORDS = TokenSet.create(TRUE, FALSE, NULL);
  public static final TokenSet TIL_LITERALS = TokenSet.create(IL_LITERAL_EXPRESSION, TRUE, FALSE);

  private HILTokenTypes() {
  }
}
