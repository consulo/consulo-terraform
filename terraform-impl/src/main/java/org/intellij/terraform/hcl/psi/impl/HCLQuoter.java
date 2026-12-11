// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.document.util.TextRange;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hil.ILLanguageInjector;

import java.util.List;
import java.util.regex.Pattern;

@NullMarked
public final class HCLQuoter {
  private static final Pattern OCTAL_REGEX = Pattern.compile("[0-7]{3}");

  private HCLQuoter() {
  }

  public static String unquote(String text) {
    return unquote(text, true, false);
  }

  public static String unquote(String text, boolean supportInterpolations) {
    return unquote(text, supportInterpolations, false);
  }

  /**
   * Returns null if failed to unquote
   */
  public static String unquote(String text, boolean supportInterpolations, boolean safe) {
    String stripQuotes = HCLPsiUtil.stripQuotes(text);
    // FIXME: Fix unescaping for single quoted string
    return unescapeStringCharacters(stripQuotes, supportInterpolations, safe);
  }

  public static String escape(String text) {
    return escape(text, true);
  }

  public static String escape(String text, boolean supportInterpolations) {
    return escapeStringCharacters(text, supportInterpolations);
  }

  private static String unescapeStringCharacters(String s, boolean supportInterpolations, boolean safe) {
    StringBuilder buffer = new StringBuilder(s.length());
    unescapeStringCharacters(s.length(), s, buffer, supportInterpolations, safe);
    return buffer.toString();
  }

  @SuppressWarnings("deprecation")
  private static String escapeStringCharacters(String s, boolean supportInterpolations) {
    int length = s.length();
    StringBuilder buffer = new StringBuilder(length);
    if (supportInterpolations && (s.contains("${") || s.contains("%{"))) {
      List<TextRange> ranges = ILLanguageInjector.getILRangesInText(s);
      int last = 0;
      for (TextRange range : ranges) {
        if (last < range.getStartOffset()) {
          String sub = s.substring(last, range.getStartOffset());
          StringUtil.escapeStringCharacters(sub.length(), sub, JavaUtil.ourEscapedSymbols, true, buffer);
        }
        escapeInterpolation(range.substring(s), buffer);
        last = range.getEndOffset();
      }
      if (last < length) {
        String sub = s.substring(last, length);
        StringUtil.escapeStringCharacters(sub.length(), sub, JavaUtil.ourEscapedSymbols, true, buffer);
      }
    }
    else {
      StringUtil.escapeStringCharacters(length, s, JavaUtil.ourEscapedSymbols, true, buffer);
    }
    return buffer.toString();
  }

  private static void escapeInterpolation(String s, StringBuilder buffer) {
    if (!s.contains("\\")) {
      buffer.append(s);
      return;
    }
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '\\') {
        buffer.append('\\');
      }
      buffer.append(c);
    }
  }

  private static void illegal(String message) {
    throw new RuntimeException(message);
  }

  private static void unescapeStringCharacters(int length, String s, StringBuilder buffer, boolean supportInterpolations, boolean safe) {
    boolean escaped = false;
    int idx = 0;
    while (idx < length) {
      char ch = s.charAt(idx);

      if (!escaped && supportInterpolations && (ch == '$' || ch == '%') && idx + 1 < length && s.charAt(idx + 1) == '{' &&
          (idx == 0 || s.charAt(idx - 1) != ch)) {
        // Interpolation
        idx += 2;
        buffer.append(ch).append('{');
        int braces = 1;
        while (idx < length && braces > 0) {
          char ch2 = s.charAt(idx);
          if (ch2 == '\\') {
            if (idx + 1 < length && s.charAt(idx + 1) == '\\') {
              idx++;
            }
          }
          else if (ch2 == '{') {
            braces++;
          }
          else if (ch2 == '}') {
            braces--;
          }
          buffer.append(ch2);
          idx++;
        }
        continue;
      }
      if (ch == '\n') {
        if (safe) buffer.append(ch);
        else illegal("Illegal character: \\n");
      }

      if (!escaped) {
        if (ch == '\\') {
          escaped = true;
        }
        else {
          buffer.append(ch);
        }
      }
      else {
        switch (ch) {
          case 'a' -> buffer.append((char)0x07);
          case 'b' -> buffer.append('\b');
          case 'f' -> buffer.append((char)0x0c);
          case 'n' -> buffer.append('\n');
          case 't' -> buffer.append('\t');
          case 'r' -> buffer.append('\r');
          case 'v' -> buffer.append((char)0x0b);

          case '\\' -> buffer.append('\\');
          case '"' -> buffer.append('"');
//          '\'' -> buffer.append('\'')

          case 'u' -> {
            if (idx + 4 < length) {
              try {
                int code = Integer.parseInt(s.substring(idx + 1, idx + 5), 16);
                idx += 4;
                buffer.append((char)code);
              }
              catch (NumberFormatException e) {
                if (safe) buffer.append('\\').append(ch);
                else throw e;
              }
            }
            else if (safe) buffer.append('\\').append(ch);
            else illegal("Illegal character: unfinished \\u");
          }

          case 'U' -> {
            if (idx + 8 < length) {
              try {
                long code = Long.parseLong(s.substring(idx + 1, idx + 9), 16);
                idx += 8;
                buffer.append((char)(int)code);
              }
              catch (NumberFormatException e) {
                if (safe) buffer.append('\\').append(ch);
                else throw e;
              }
            }
            else if (safe) buffer.append('\\').append(ch);
            else illegal("Illegal character: unfinished \\U");
          }

          case 'X' -> {
            if (idx + 2 < length) {
              try {
                int code = Integer.parseInt(s.substring(idx + 1, idx + 3), 16);
                idx += 2;
                buffer.append((char)code);
              }
              catch (NumberFormatException e) {
                if (safe) buffer.append('\\').append(ch);
                else throw e;
              }
            }
            else if (safe) buffer.append('\\').append(ch);
            else illegal("Illegal character: unfinished \\U");
          }

          case '0', '1', '2', '3', '4', '5', '6', '7' -> {
            if (idx + 2 < length) {
              String sub = s.substring(idx, idx + 3);
              if (OCTAL_REGEX.matcher(sub).matches()) {
                try {
                  int code = Integer.parseInt(sub, 8);
                  idx += 2;
                  buffer.append((char)code);
                }
                catch (NumberFormatException e) {
                  if (safe) buffer.append('\\').append(ch);
                  else throw e;
                }
              }
              else if (safe) buffer.append('\\').append(ch);
              else illegal("Illegal character: incorrect octal: " + sub);
            }
            else if (safe) buffer.append('\\').append(ch);
            else illegal("Illegal character: unfinished octal");
          }

          default -> {
            if (safe) buffer.append('\\').append(ch);
            else illegal("Illegal character: " + (int)ch);
          }
        }
        escaped = false;
      }
      idx++;
    }

    if (escaped) {
      if (safe) buffer.append('\\');
      else illegal("Illegal character: unfinished escaping");
    }
  }
}
