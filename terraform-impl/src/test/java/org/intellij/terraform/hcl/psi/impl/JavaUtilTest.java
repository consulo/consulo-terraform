// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import consulo.document.util.TextRange;
import consulo.util.lang.Pair;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class JavaUtilTest {
  @Test
  public void testDoGetTextFragments() throws Exception {
    doTestDoGetTextFragments("\"\""); // No fragments in empty string literal
    doTestDoGetTextFragments("\"x\"", f(1, 1, "x"));
    doTestDoGetTextFragments("\"word\"", f(1, 4, "word"));
    doTestDoGetTextFragments("\"a\\\"b\"", f(1, 1, "a"), f(2, 2, "\""), f(4, 1, "b"));
    doTestDoGetTextFragments("\"\\\"\"", f(1, 2, "\""));
    doTestDoGetTextFragments("\"a\\\"\"", f(1, 1, "a"), f(2, 2, "\""));

    doTestDoGetTextFragments("\"${}\"", f(1, 3, "${}"));
    doTestDoGetTextFragments("\"${\"\"}\"", f(1, 5, "${\"\"}"));
    doTestDoGetTextFragments("\"a${}b\"", f(1, 1, "a"), f(2, 3, "${}"), f(5, 1, "b"));
    doTestDoGetTextFragments("\"${}${}\"", f(1, 3, "${}"), f(4, 3, "${}"));
    doTestDoGetTextFragments("\"${}x${}\"", f(1, 3, "${}"), f(4, 1, "x"), f(5, 3, "${}"));
    doTestDoGetTextFragments("\"${baz}\"", f(1, 6, "${baz}"));
    doTestDoGetTextFragments("\"${\"baz\"}\"", f(1, 8, "${\"baz\"}"));
    doTestDoGetTextFragments("\"${\\\"baz\\\"}\"", f(1, 10, "${\\\"baz\\\"}"));

    doTestDoGetTextFragments("\"a$${}b\"", f(1, 6, "a$${}b"));
    doTestDoGetTextFragments("\"a%%{}b\"", f(1, 6, "a%%{}b"));
    doTestDoGetTextFragments("\"a%{}b\"", f(1, 1, "a"), f(2, 3, "%{}"), f(5, 1, "b"));
  }

  @Test
  public void testDoGetTextFragments_EscapeCodes() throws Exception {
    doTestDoGetTextFragments("\"a\\tb\"", f(1, 1, "a"), f(2, 2, "\t"), f(4, 1, "b"));
    List<Pair<TextRange, String>> expected = new ArrayList<>();
    char[] chars = {'"', '\\', '\b', '\u000C', '\n', '\r', '\t', '\u000B', '\u0007'};
    for (int i = 0; i < chars.length; i++) {
      char c = chars[i];
      expected.add(f(i * 3 + 1, 2, String.valueOf(c)));
      expected.add(f(i * 3 + 1 + 2, 1, " "));
    }
    //noinspection unchecked
    doTestDoGetTextFragments("\"\\\" \\\\ \\b \\f \\n \\r \\t \\v \\a \"", expected.toArray(new Pair[0]));

  }

  @Test
  public void testDoGetTextFragments_EscapeCodes_WithNumbers() throws Exception {
    doTestDoGetTextFragments("\"\\120 \"", f(1, 4, "\\120"), f(5, 1, " "));
    doTestDoGetTextFragments("\"\\X50 \"", f(1, 4, "\\X50"), f(5, 1, " "));
    doTestDoGetTextFragments("\"\\u0050 \"", f(1, 6, "\\u0050"), f(7, 1, " "));
    doTestDoGetTextFragments("\"\\U00000050 \"", f(1, 10, "\\U00000050"), f(11, 1, " "));
  }

  @Test
  public void testDoGetTextFragments_EscapeCodes_InsideInterpolations() throws Exception {
    doTestDoGetTextFragments("\"${\"\\n\\u0050\"} \"", f(1, 13, "${\"\\n\\u0050\"}"), f(14, 1, " "));
  }

  @Test
  public void testDoGetTextFragments_ClosingCurlyBracesInStrings() throws Exception {
    doTestDoGetTextFragments("\"${x(\"}\", \"$\")}\"", f(1, 14, "${x(\"}\", \"$\")}"));
    doTestDoGetTextFragments("\"${x(\"}\")}\"", f(1, 9, "${x(\"}\")}"));
  }

  private static Pair<TextRange, String> f(int start, int length, String value) {
    return Pair.create(TextRange.from(start, length), value);
  }

  @SafeVarargs
  private static void doTestDoGetTextFragments(String text, Pair<TextRange, String>... expected) {
    List<Pair<TextRange, String>> rangesAndValues = List.of(expected);
    List<Pair<TextRange, String>> fragments = new ArrayList<>();
    for (Pair<TextRange, String> fragment : JavaUtil.doGetTextFragments(text, true, true)) {
      fragments.add(Pair.create(fragment.first, fragment.second));
    }
    assertEquals(rangesAndValues, fragments);
  }
}
