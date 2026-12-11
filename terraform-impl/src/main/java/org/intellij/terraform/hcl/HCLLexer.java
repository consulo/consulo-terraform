// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl;

import org.intellij.terraform.TfFlexAdapter;

import java.util.EnumSet;

public class HCLLexer extends TfFlexAdapter {
  private static final int STRING_START_MASK = 0xFFFF << 0x10; // 0xFFFF0000
  private static final int IN_SINGLE_QUOTED_STRING = 1 << 15;
  private static final int IN_STRING = 1 << 14;
  private static final int HIL_MASK = 0x00003F00; // 8-13

  private static final int HEREDOC_MARKER_LENGTH = 0x7F00; // 7bit positive number (0-127)
  private static final int HEREDOC_MARKER_INDENTED = 0x8000; // boolean
  private static final int HEREDOC_MARKER_WEAK_HASH = STRING_START_MASK; // half of int

  private static final int JFLEX_STATE_MASK = 0xFF;

  private final EnumSet<HCLCapability> capabilities;

  public HCLLexer() {
    this(EnumSet.noneOf(HCLCapability.class));
  }

  public HCLLexer(EnumSet<HCLCapability> capabilities) {
    super(new _HCLLexer(capabilities));
    this.capabilities = capabilities;
  }

  @Override
  public _HCLLexer getFlex() {
    return (_HCLLexer)super.getFlex();
  }

  @Override
  public void start(CharSequence buffer, int startOffset, int endOffset, int state) {
    _HCLLexer lexer = getFlex();
    if (isLexerInHereDocLineState(state)) {
      lexer.myHereDocMarkerLength = (state & HEREDOC_MARKER_LENGTH) >>> 0x8;
      lexer.myHereDocIndented = (state & HEREDOC_MARKER_INDENTED) != 0;
      lexer.myHereDocMarkerWeakHash = (state & HEREDOC_MARKER_WEAK_HASH) >>> 0x10;
    }
    else if (capabilities.contains(HCLCapability.INTERPOLATION_LANGUAGE)) {
      if (!isLexerInStringOrHILState(state) || (state & IN_STRING) == 0) {
        lexer.stringType = _HCLLexer.StringType.None;
        lexer.stringStart = -1;
        lexer.hil = 0;
      }
      else {
        lexer.stringType = (state & IN_SINGLE_QUOTED_STRING) == 0 ? _HCLLexer.StringType.DoubleQ : _HCLLexer.StringType.SingleQ;
        lexer.stringStart = (state & STRING_START_MASK) >>> 0x10;
        lexer.hil = (state & HIL_MASK) >>> 8;
      }
    }
    super.start(buffer, startOffset, endOffset, state & JFLEX_STATE_MASK);
  }

  private static boolean isLexerInHereDocLineState(int state) {
    return (state & JFLEX_STATE_MASK) == _HCLLexer.S_HEREDOC_LINE;
  }

  private static boolean isLexerInStringOrHILState(int state) {
    int s = state & JFLEX_STATE_MASK;
    return s == _HCLLexer.S_STRING || s == _HCLLexer.D_STRING || s == _HCLLexer.HIL_EXPRESSION;
  }

  @Override
  public int getState() {
    _HCLLexer lexer = getFlex();
    int state = super.getState();
    assert (state & ~JFLEX_STATE_MASK) == 0 : "State outside JFLEX_STATE_MASK (" + JFLEX_STATE_MASK + ") should not be used by JFLex lexer";
    state = state & JFLEX_STATE_MASK;
    if (isLexerInHereDocLineState(state)) {
      state = state | (((lexer.myHereDocMarkerLength & 0x7F) << 0x8) & HEREDOC_MARKER_LENGTH);
      state = state | (((lexer.myHereDocIndented ? 0x80 : 0x0) << 0x8) & HEREDOC_MARKER_LENGTH);
      state = state | (((lexer.myHereDocMarkerWeakHash & 0xFFFF) << 0x10) & HEREDOC_MARKER_WEAK_HASH);
    }
    else if (capabilities.contains(HCLCapability.INTERPOLATION_LANGUAGE)) {
      _HCLLexer.StringType type = lexer.stringType;
      if (type != _HCLLexer.StringType.None) {
        state = state | IN_STRING;
        if (type == _HCLLexer.StringType.SingleQ) {
          state = state | IN_SINGLE_QUOTED_STRING;
        }
      }
      state = state | (((lexer.hil & 0x3f) << 8) & HIL_MASK);
    }
    return state;
  }
}
