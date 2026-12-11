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
import consulo.language.lexer.LexerBase;
import org.jspecify.annotations.Nullable;

/**
 * Wraps a JFlex lexer generated on the {@link LexerBase} skeleton and starts every token at the end of the previous one.
 * <p>
 * The generated lexer starts a token at the start of the last matched rule. The HCL, HIL and template lexers have
 * rules that consume text without returning a token (string and interpolation contents); the text they consume belongs
 * to the next returned token.
 */
public class TfFlexAdapter extends LexerBase {
  private final LexerBase myFlex;
  private int myTokenStart;

  public TfFlexAdapter(LexerBase flex) {
    myFlex = flex;
  }

  public LexerBase getFlex() {
    return myFlex;
  }

  @Override
  public void start(CharSequence buffer, int startOffset, int endOffset, int initialState) {
    myFlex.start(buffer, startOffset, endOffset, initialState);
    myTokenStart = startOffset;
  }

  @Override
  public int getState() {
    return myFlex.getState();
  }

  @Override
  public @Nullable IElementType getTokenType() {
    return myFlex.getTokenType();
  }

  @Override
  public int getTokenStart() {
    return myTokenStart;
  }

  @Override
  public int getTokenEnd() {
    return myFlex.getTokenEnd();
  }

  @Override
  public void advance() {
    myTokenStart = myFlex.getTokenEnd();
    myFlex.advance();
  }

  @Override
  public CharSequence getBufferSequence() {
    return myFlex.getBufferSequence();
  }

  @Override
  public int getBufferEnd() {
    return myFlex.getBufferEnd();
  }
}
