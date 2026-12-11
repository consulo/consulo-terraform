// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl;

import consulo.language.ast.TokenSet;

public final class HCLTokenTypes {
  static {
    assert HCLElementTypes.OP_PLUS != null;
  }

  private HCLTokenTypes() {
  }

  private static final TokenSet HCL_BINARY_OPERATORS = TokenSet.create(
    HCLElementTypes.OP_PLUS, HCLElementTypes.OP_MINUS, HCLElementTypes.OP_MUL, HCLElementTypes.OP_DIV, HCLElementTypes.OP_MOD,
    HCLElementTypes.OP_EQUAL, HCLElementTypes.OP_NOT_EQUAL,
    HCLElementTypes.OP_LESS, HCLElementTypes.OP_GREATER, HCLElementTypes.OP_LESS_OR_EQUAL, HCLElementTypes.OP_GREATER_OR_EQUAL,
    HCLElementTypes.OP_AND_AND, HCLElementTypes.OP_OR_OR
  );

  public static final TokenSet HCL_UNARY_OPERATORS = TokenSet.create(
    HCLElementTypes.OP_PLUS, HCLElementTypes.OP_MINUS, HCLElementTypes.OP_NOT
  );

  private static final TokenSet HCL_TERNARY_OPERATOR_TOKENS = TokenSet.create(
    HCLElementTypes.OP_QUEST, HCLElementTypes.OP_COLON
  );

  public static final TokenSet HCL_ALL_OPERATORS = TokenSet.orSet(HCL_UNARY_OPERATORS, HCL_BINARY_OPERATORS, HCL_TERNARY_OPERATOR_TOKENS);

  public static final TokenSet STRING_LITERALS = TokenSet.create(HCLElementTypes.SINGLE_QUOTED_STRING, HCLElementTypes.DOUBLE_QUOTED_STRING);

  public static final TokenSet IDENTIFYING_LITERALS = TokenSet.create(HCLElementTypes.SINGLE_QUOTED_STRING, HCLElementTypes.DOUBLE_QUOTED_STRING,
                                                                      HCLElementTypes.ID);

  public static final TokenSet HCL_BRACES = TokenSet.create(HCLElementTypes.L_CURLY, HCLElementTypes.R_CURLY);

  public static final TokenSet HCL_BRACKETS = TokenSet.create(HCLElementTypes.L_BRACKET, HCLElementTypes.R_BRACKET);

  public static final TokenSet HCL_CONTAINERS = TokenSet.create(HCLElementTypes.OBJECT, HCLElementTypes.BLOCK_OBJECT, HCLElementTypes.ARRAY,
                                                                HCLElementTypes.FOR_ARRAY_EXPRESSION, HCLElementTypes.FOR_OBJECT_EXPRESSION,
                                                                HCLElementTypes.CONDITIONAL_EXPRESSION);

  public static final TokenSet HCL_BOOLEANS = TokenSet.create(HCLElementTypes.TRUE, HCLElementTypes.FALSE);

  public static final TokenSet HCL_KEYWORDS = TokenSet.create(HCLElementTypes.TRUE, HCLElementTypes.FALSE, HCLElementTypes.NULL);

  public static final TokenSet HCL_LITERALS = TokenSet.create(HCLElementTypes.STRING_LITERAL, HCLElementTypes.NUMBER_LITERAL,
                                                              HCLElementTypes.NULL_LITERAL, HCLElementTypes.TRUE, HCLElementTypes.FALSE);

  public static final TokenSet HCL_VALUES = TokenSet.orSet(HCL_CONTAINERS, HCL_LITERALS);

  public static final TokenSet HCL_LINE_COMMENTS = TokenSet.create(HCLElementTypes.LINE_C_COMMENT, HCLElementTypes.LINE_HASH_COMMENT);

  public static final TokenSet HCL_COMMENTARIES = TokenSet.create(HCLElementTypes.BLOCK_COMMENT, HCLElementTypes.LINE_C_COMMENT,
                                                                  HCLElementTypes.LINE_HASH_COMMENT);
}
