// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

import org.intellij.terraform.TfFlexAdapter;

import static org.intellij.terraform.hil._HILLexer.INTERPOLATION;
import static org.intellij.terraform.hil._HILLexer.STRING;

public class HILLexer extends TfFlexAdapter {
  private static final int STRING_START_MASK = 0xFFFF << 0x10; // 0xFFFF0000
  private static final int IN_STRING = 1 << 14;
  private static final int HIL_MASK = 0x00003F00; // 8-13

  private static final int JFLEX_STATE_MASK = 0xFF;

  public HILLexer() {
    super(new _HILLexer());
  }

  @Override
  public _HILLexer getFlex() {
    return (_HILLexer)super.getFlex();
  }

  @Override
  public void start(CharSequence buffer, int startOffset, int endOffset, int state) {
    _HILLexer lexer = getFlex();
    if (!isLexerInStringOrHILState(state) || (state & IN_STRING) == 0) {
      lexer.stringStart = -1;
      lexer.hil = 0;
    }
    else {
      lexer.stringStart = (state & STRING_START_MASK) >>> 0x10;
      lexer.hil = (state & HIL_MASK) >>> 8;
    }
    super.start(buffer, startOffset, endOffset, state & JFLEX_STATE_MASK);
  }

  private static boolean isLexerInStringOrHILState(int state) {
    return switch (state & JFLEX_STATE_MASK) {
      case STRING -> true;
      case INTERPOLATION -> true;
      default -> false;
    };
  }

  @Override
  public int getState() {
    _HILLexer lexer = getFlex();
    int state = super.getState();
    assert (state & ~JFLEX_STATE_MASK) == 0 : "State outside JFLEX_STATE_MASK (" + JFLEX_STATE_MASK + ") should not be used by JFLex lexer";
    state = state & JFLEX_STATE_MASK;
    if (lexer.stringStart != -1) {
      state = state | IN_STRING;
    }
    state = state | (((lexer.hil & 0x3f) << 8) & HIL_MASK);
    return state;
  }
}
