// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi.template;

import consulo.language.ast.IElementType;
import consulo.language.ast.TokenSet;
import consulo.language.impl.parser.GeneratedParserUtilBase;
import consulo.language.parser.PsiBuilder;
import consulo.language.parser.PsiParser;
import org.intellij.terraform.hil.HILElementTypes;
import org.jspecify.annotations.Nullable;

import java.util.LinkedList;

public class HilTemplatingAwarePsiBuilder extends GeneratedParserUtilBase.Builder {
  public HilTemplatingAwarePsiBuilder(PsiBuilder builder,
                                      GeneratedParserUtilBase.ErrorState state_,
                                      PsiParser parser_) {
    super(builder, state_, parser_);
  }

  public boolean isTemplatingSupported() {
    return parser instanceof HILTemplateParser;
  }

  public enum ExpectedConstruction {
    END_FOR(TokenSet.create(HILElementTypes.ENDFOR_KEYWORD)), END_IF(TokenSet.create(HILElementTypes.ENDIF_KEYWORD, HILElementTypes.ELSE_KEYWORD));

    private final TokenSet expectedTokenSet;

    ExpectedConstruction(TokenSet expectedTokenSet) {
      this.expectedTokenSet = expectedTokenSet;
    }

    public TokenSet getExpectedTokenSet() {
      return expectedTokenSet;
    }
  }

  private final LinkedList<ExpectedConstruction> expectationStack = new LinkedList<>();

  public void expectForEnd() {
    expectationStack.push(ExpectedConstruction.END_FOR);
  }

  public void expectIfEnd() {
    expectationStack.push(ExpectedConstruction.END_IF);
  }

  public void removeForEndExpectation() {
    if (expectationStack.peek() == ExpectedConstruction.END_FOR) {
      expectationStack.pop();
    }
  }

  public void removeIfEndExpectation() {
    if (expectationStack.peek() == ExpectedConstruction.END_IF) {
      expectationStack.pop();
    }
  }

  public boolean isControlStructureTokenExpected(@Nullable IElementType tokenType) {
    ExpectedConstruction peek = expectationStack.peek();
    return peek != null && peek.getExpectedTokenSet().contains(tokenType);
  }
}
