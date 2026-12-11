/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.intellij.terraform;

import consulo.language.ast.IElementType;
import consulo.language.lexer.Lexer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Lexer test helpers: the token dump, the comparison with the expected tokens and the restart check
 * (restart from every position where the lexer state is zero).
 */
public final class LexerTestFixture {
  private final Supplier<? extends Lexer> myLexerFactory;
  private final boolean myCheckRestart;

  public LexerTestFixture(Supplier<? extends Lexer> lexerFactory) {
    this(lexerFactory, true);
  }

  public LexerTestFixture(Supplier<? extends Lexer> lexerFactory, boolean checkRestart) {
    myLexerFactory = lexerFactory;
    myCheckRestart = checkRestart;
  }

  public Lexer createLexer() {
    return myLexerFactory.get();
  }

  public void doTest(String text, String expected) {
    String result = printTokens(text, 0, createLexer());
    assertSameLexerTokens(expected, result);
    if (myCheckRestart) {
      checkCorrectRestart(text);
    }
  }

  public static void assertSameLexerTokens(String expected, String actual) {
    assertEquals(convertLineSeparators(trim(expected)), convertLineSeparators(trim(actual)));
  }

  private static String convertLineSeparators(String text) {
    return text.replace("\r\n", "\n").replace('\r', '\n');
  }

  private static String trim(String text) {
    return text.trim();
  }

  public static String printTokens(CharSequence text, int start, Lexer lexer) {
    lexer.start(text, start, text.length());
    StringBuilder result = new StringBuilder();
    IElementType tokenType;
    while ((tokenType = lexer.getTokenType()) != null) {
      String tokenText = text.subSequence(lexer.getTokenStart(), lexer.getTokenEnd()).toString().replace("\n", "\\n");
      result.append(tokenType).append(" ('").append(tokenText).append("')\n");
      lexer.advance();
    }
    return result.toString();
  }

  private record TokenState(IElementType type, int offset, int state) {
    @Override
    public String toString() {
      return "TokenState[type=" + type + ", offset=" + offset + ", state=" + state + "]";
    }
  }

  public void checkCorrectRestart(String text) {
    Lexer mainLexer = createLexer();
    List<TokenState> allTokens = tokenize(text, 0, 0, mainLexer);
    Lexer auxLexer = createLexer();
    auxLexer.start(text);
    int index = 0;
    while (auxLexer.getTokenType() != null) {
      int state = auxLexer.getState();
      if (state == 0) {
        int tokenStart = auxLexer.getTokenStart();
        List<TokenState> expectedTokens = allTokens.subList(index, allTokens.size());
        List<TokenState> restartedTokens = tokenize(text, tokenStart, state, mainLexer);
        assertEquals(join(expectedTokens), join(restartedTokens),
                     "Restarting impossible from offset " + tokenStart + "\nAll tokens <type, offset, lexer state>: " + allTokens);
      }
      index++;
      auxLexer.advance();
    }
  }

  private static String join(List<TokenState> tokens) {
    StringBuilder builder = new StringBuilder();
    for (int i = 0; i < tokens.size(); i++) {
      if (i > 0) builder.append('\n');
      builder.append(tokens.get(i));
    }
    return builder.toString();
  }

  private static List<TokenState> tokenize(String text, int start, int state, Lexer lexer) {
    lexer.start(text, start, text.length(), state);
    List<TokenState> tokens = new ArrayList<>();
    IElementType type;
    while ((type = lexer.getTokenType()) != null) {
      tokens.add(new TokenState(type, lexer.getTokenStart(), lexer.getState()));
      lexer.advance();
    }
    return tokens;
  }
}
