// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.application.util.CachedValueProvider;
import consulo.document.util.TextRange;
import consulo.language.psi.util.LanguageCachedValueUtil;
import consulo.util.collection.SmartList;
import consulo.util.dataholder.Key;
import consulo.util.lang.Pair;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.hcl.psi.HCLHeredocContent;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.UtilKt;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

@NullMarked
public final class JavaUtil {
  private static final Key<List<Pair<TextRange, String>>> STRING_FRAGMENTS = Key.create("HCL string fragments");
  public static final String ourEscapesTable = "\"\"\\\\b\bf\fn\nr\rt\tv\013a\007";
  public static final String ourEscapedSymbols = "\"\\\b\f\n\r\t\013\007";

  public static List<Pair<TextRange, String>> getTextFragments(HCLStringLiteral literal) {
    List<Pair<TextRange, String>> result = Objects.requireNonNull(literal.getFirstChild()).getUserData(STRING_FRAGMENTS);
    if (result != null) return result;
    result = doGetTextFragments(literal.getText(), UtilKt.isInHCLFileWithInterpolations(literal), true);

    literal.getFirstChild().putUserData(STRING_FRAGMENTS, result);
    return result;
  }

  public static List<Pair<TextRange, String>> getTextFragments(final HCLHeredocContent content) {
    return LanguageCachedValueUtil.getCachedValue(content, () -> {
      List<Pair<TextRange, String>> result = doGetTextFragments(content.getText(), UtilKt.isInHCLFileWithInterpolations(content), false);
      return CachedValueProvider.Result.create(result, content);
    });
  }

  public static List<Pair<TextRange, String>> doGetTextFragments(String text, boolean interpolations, boolean quotes) {
    List<Pair<TextRange, String>> result = new SmartList<>();
    final int length = text.length();
    int pos = quotes ? 1 : 0, unescapedSequenceStart = pos;
    int braces = 0;
    while (pos < length) {

      final char c = text.charAt(pos);
      if (interpolations && (c == '$'|| c == '%') && pos + 1 < length && text.charAt(pos + 1) == '{' && (pos == 0 || text.charAt(pos - 1) != c)) {
        if (unescapedSequenceStart != pos) {
          result.add(Pair.create(new TextRange(unescapedSequenceStart, pos), text.substring(unescapedSequenceStart, pos)));
        }
        unescapedSequenceStart = pos;
        pos += 2;
        braces++;
        boolean inString = false;
        while (pos < length && braces > 0) {
          final char c2 = text.charAt(pos);
          if (!inString && c2 == '{') {
            braces++;
          } else if (!inString && c2 == '}') {
            braces--;
          } else if (c2 == '"' && (pos == 0 || text.charAt(pos-1) != '\\')) {
            inString = !inString;
          }
          pos++;
        }
        result.add(Pair.create(new TextRange(unescapedSequenceStart, pos), text.substring(unescapedSequenceStart, pos)));
        unescapedSequenceStart = pos;
        continue;
      }

      if (c == '\\') {
        if (unescapedSequenceStart != pos) {
          result.add(Pair.create(new TextRange(unescapedSequenceStart, pos), text.substring(unescapedSequenceStart, pos)));
        }
        if (pos == length - 1) {
          result.add(Pair.create(new TextRange(pos, pos + 1), "\\"));
          break;
        }
        final char next = text.charAt(pos + 1);
        switch (next) {
          case '"', '\\', 'a', 'b', 'f', 'n', 'v', 'r', 't' -> {
            final int idx = ourEscapesTable.indexOf(next);
            result.add(Pair.create(new TextRange(pos, pos + 2), ourEscapesTable.substring(idx + 1, idx + 2)));
            pos += 2;
          }
          case 'u' -> {
            int i = pos + 2;
            for (; i < pos + 6; i++) {
              if (i == length || !StringUtil.isHexDigit(text.charAt(i))) {
                break;
              }
            }
            result.add(Pair.create(new TextRange(pos, i), text.substring(pos, i)));
            pos = i;
          }
          case 'U' -> {
            int i = pos + 2;
            for (; i < pos + 10; i++) {
              if (i == length || !StringUtil.isHexDigit(text.charAt(i))) {
                break;
              }
            }
            result.add(Pair.create(new TextRange(pos, i), text.substring(pos, i)));
            pos = i;
          }
          case 'X' -> {
            int i = pos + 2;
            for (; i < pos + 4; i++) {
              if (i == length || !StringUtil.isHexDigit(text.charAt(i))) {
                break;
              }
            }
            result.add(Pair.create(new TextRange(pos, i), text.substring(pos, i)));
            pos = i;
          }
          case '0', '1', '2', '3', '4', '5', '6', '7' -> {
            int i = pos + 1;
            for (; i < pos + 4; i++) {
              if (i == length || !isOctalDigit(text.charAt(i))) {
                break;
              }
            }
            result.add(Pair.create(new TextRange(pos, i), text.substring(pos, i)));
            pos = i;
          }
          default -> {
            result.add(Pair.create(new TextRange(pos, pos + 2), text.substring(pos, pos + 2)));
            pos += 2;
          }
        }
        unescapedSequenceStart = pos;
      } else {
        pos++;
      }
    }
    final int contentEnd = quotes && text.charAt(0) == text.charAt(length - 1) ? length - 1 : length;
    if (unescapedSequenceStart < contentEnd) {
      result.add(Pair.create(new TextRange(unescapedSequenceStart, contentEnd), text.substring(unescapedSequenceStart, contentEnd)));
    }
    return Collections.unmodifiableList(result);
  }

  private static boolean isOctalDigit(char c) {
    return '0' <= c && c <= '7';
  }
}
