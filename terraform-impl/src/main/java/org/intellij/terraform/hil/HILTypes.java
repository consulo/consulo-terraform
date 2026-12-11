// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

import consulo.language.ast.TokenSet;

import static org.intellij.terraform.hil.HILElementTypes.*;

public final class HILTypes {
  public static final TokenSet ILBinaryNumericOnlyOperations = TokenSet.create(
    IL_BINARY_RELATIONAL_EXPRESSION,
    IL_BINARY_ADDITION_EXPRESSION,
    IL_BINARY_MULTIPLY_EXPRESSION
  );
  public static final TokenSet ILBinaryBooleanOnlyOperations = TokenSet.create(
    IL_BINARY_AND_EXPRESSION,
    IL_BINARY_OR_EXPRESSION
  );

  private HILTypes() {
  }
}
