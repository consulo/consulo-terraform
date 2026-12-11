// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

import consulo.language.ast.IElementType;
import consulo.language.ast.TokenSet;

import static org.intellij.terraform.hil.HILElementTypes.*;

public class HILElementType extends IElementType {
  // Ensure this token set equals to ILExpression bnf rule
  public static final TokenSet IL_EXPRESSIONS = TokenSet.create(
    IL_PARENTHESIZED_EXPRESSION,
    IL_EXPRESSION_HOLDER,
    IL_INDEX_SELECT_EXPRESSION,
    IL_SELECT_EXPRESSION,
    IL_CONDITIONAL_EXPRESSION,
    IL_BINARY_RELATIONAL_EXPRESSION,
    IL_BINARY_EQUALITY_EXPRESSION,
    IL_BINARY_OR_EXPRESSION,
    IL_BINARY_AND_EXPRESSION,
    IL_BINARY_ADDITION_EXPRESSION,
    IL_BINARY_MULTIPLY_EXPRESSION,
    IL_METHOD_CALL_EXPRESSION,
    IL_LITERAL_EXPRESSION,
    IL_UNARY_EXPRESSION,
    IL_VARIABLE
  );

  public HILElementType(String debugName) {
    super(debugName, HILLanguage.INSTANCE);
  }
}
