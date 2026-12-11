// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.document.util.TextRange;
import consulo.language.psi.LiteralTextEscaper;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.jspecify.annotations.Nullable;

@NullMarked
public class HCLStringLiteralTextEscaper extends LiteralTextEscaper<HCLStringLiteralMixin> {
  private final boolean interpolations;
  private int @Nullable [] outSourceOffsets;

  public HCLStringLiteralTextEscaper(HCLStringLiteralMixin host) {
    this(host, UtilKt.isInHCLFileWithInterpolations(host));
  }

  public HCLStringLiteralTextEscaper(HCLStringLiteralMixin host, boolean interpolations) {
    super(host);
    this.interpolations = interpolations;
  }

  public boolean getInterpolations() {
    return interpolations;
  }

  @Override
  public boolean isOneLine() {
    return false;
  }

  @Override
  public boolean decode(TextRange rangeInsideHost, StringBuilder outChars) {
    String subText = rangeInsideHost.substring(myHost.getText());
    int[] array = new int[subText.length() + 1];
    boolean success = parseStringCharacters(subText, outChars, array, interpolations);
    outSourceOffsets = array;
    return success;
  }

  @Override
  public int getOffsetInHost(int offsetInDecoded, TextRange rangeInsideHost) {
    int[] offsets = outSourceOffsets;
    if (offsets == null) throw new IllegalStateException("#decode was not called");
    int result = offsetInDecoded < offsets.length ? offsets[offsetInDecoded] : -1;
    if (result == -1) return -1;
    return Math.min(result, rangeInsideHost.getLength()) + rangeInsideHost.getStartOffset();
  }

  @Override
  public TextRange getRelevantTextRange() {
    if (myHost.getTextLength() <= 1) return TextRange.EMPTY_RANGE;
    return TextRange.create(1, myHost.getTextLength() - 1);
  }

  public static boolean parseStringCharacters(String chars, StringBuilder outChars, int @Nullable [] sourceOffsets, boolean interpolations) {
    assert sourceOffsets == null || sourceOffsets.length == chars.length() + 1;

    if (chars.indexOf('\\') < 0) {
      outChars.append(chars);
      if (sourceOffsets != null) {
        for (int i = 0; i < sourceOffsets.length; i++) {
          sourceOffsets[i] = i;
        }
      }
      return true;
    }

    int index = 0;
    final int outOffset = outChars.length();
    int braces = 0;
    while (index < chars.length()) {
      char c = chars.charAt(index++);
      if (sourceOffsets != null) {
        sourceOffsets[outChars.length() - outOffset] = index - 1;
        sourceOffsets[outChars.length() + 1 - outOffset] = index;
      }

      if (interpolations && braces == 0 && c == '$' && index < chars.length() && chars.charAt(index) == '{') {
        outChars.append(c);
        c = chars.charAt(index++);
        if (sourceOffsets != null) {
          sourceOffsets[outChars.length() - outOffset] = index - 1;
          sourceOffsets[outChars.length() + 1 - outOffset] = index;
        }
        outChars.append(c);
        braces++;
        continue;
      }
      if (braces > 0) {
        if (c == '{') braces++;
        else if (c == '}') braces--;
        outChars.append(c);
        continue;
      }

      if (c != '\\') {
        outChars.append(c);
        continue;
      }
      if (index == chars.length()) return false;
      c = chars.charAt(index++);
      switch (c) {
        case 'a' -> outChars.append((char)0x07);
        case 'b' -> outChars.append('\b');
        case 'f' -> outChars.append((char)0x0c);
        case 'n' -> outChars.append('\n');
        case 't' -> outChars.append('\t');
        case 'r' -> outChars.append('\r');
        case 'v' -> outChars.append((char)0x0b);

        case '\\' -> outChars.append('\\');
        case '"' -> outChars.append('"');

        case '0', '1', '2', '3', '4', '5', '6', '7' -> {
          // TODO: Consider simplify to just three digits
          char startC = c;
          int v = c - '0';
          if (index < chars.length()) {
            c = chars.charAt(index++);
            if (c >= '0' && c <= '7') {
              v = v << 3;
              v += c - '0';
              if (startC <= '3' && index < chars.length()) {
                c = chars.charAt(index++);
                if (c >= '0' && c <= '7') {
                  v = v << 3;
                  v += c - '0';
                }
                else {
                  index--;
                }
              }
            }
            else {
              index--;
            }
          }
          outChars.append((char)v);
        }

        case 'X' -> {
          if (index + 2 <= chars.length()) {
            try {
              int code = Integer.parseInt(chars.substring(index, index + 2), 16);
              //line separators are invalid here
              if (code == 0x000a || code == 0x000d) return false; // WTF?
              c = chars.charAt(index);
              if (c == '+' || c == '-') return false; // WTF?
              outChars.append((char)code);
              index += 2;
            }
            catch (Exception e) {
              return false;
            }
          }
          else {
            return false;
          }
        }
        case 'u' -> {
          if (index + 4 <= chars.length()) {
            try {
              int code = Integer.parseInt(chars.substring(index, index + 4), 16);
              //line separators are invalid here
              if (code == 0x000a || code == 0x000d) return false; // WTF?
              c = chars.charAt(index);
              if (c == '+' || c == '-') return false; // WTF?
              outChars.append((char)code);
              index += 4;
            }
            catch (Exception e) {
              return false;
            }
          }
          else {
            return false;
          }
        }
        case 'U' -> {
          if (index + 8 <= chars.length()) {
            try {
              long code = Long.parseLong(chars.substring(index, index + 8), 16);
              //line separators are invalid here
              if (code == 0x000aL || code == 0x000dL) return false; // WTF?
              c = chars.charAt(index);
              if (c == '+' || c == '-') return false; // WTF?
              outChars.append((char)(int)code);
              index += 8;
            }
            catch (Exception e) {
              return false;
            }
          }
          else {
            return false;
          }
        }

        default -> {
          return false;
        }
      }
      if (sourceOffsets != null) {
        sourceOffsets[outChars.length() - outOffset] = index;
      }
    }
    return true;
  }
}
