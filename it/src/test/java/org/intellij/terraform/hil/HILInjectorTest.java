// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

import consulo.document.util.TextRange;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class HILInjectorTest {
  @Test
  public void testOneInjection() {
    doTestRanges("${}", 0, 3);
    doTestRanges("  ${}  ", 2, 3);
    doTestRanges("'${}'", 1, 3);
    doTestRanges("\"${}\"", 1, 3);
    doTestRanges("\"${{}}\"", 1, 5);
    doTestRanges("{${}}", 1, 3);
  }

  @Test
  public void testInceptionInjection() {
    doTestRanges("${${}}", 0, 6);
    doTestRanges("  ${${}}  ", 2, 6);
    doTestRanges("'${${}}'", 1, 6);
    doTestRanges("\"${${}}\"", 1, 6);
    doTestRanges("\"${${{}}}\"", 1, 8);
  }

  @Test
  public void testIncorrectInceptionInjection() {
    doTestRanges("${${}", 0, 5);
    doTestRanges("  ${${}  ", 2, 7);
    doTestRanges("'${${}'", 1, 6);
    doTestRanges("\"${${}\"", 1, 6);
    doTestRanges("${${}${}", 0, 8);
    doTestRanges("${${${}${}", 0, 10);
  }

  @Test
  public void testMultipleInjections() {
    doTestRanges("${}${}", 0, 3, 3, 3);
    doTestRanges("${}}${}", 0, 3, 4, 3);
    doTestRanges("${}{}${}", 0, 3, 5, 3);
    doTestRanges("  ${}  ${}  ", 2, 3, 7, 3);
    doTestRanges("\"${}\" '${}'", 1, 3, 7, 3);
    doTestRanges("\"${}' '${}\"", 1, 3, 7, 3);
  }

  @Test
  public void testComplexInjection() {
    doTestRanges("${a(\"b\",12)}", 0, 12);
  }

  @Test
  public void testInjectionWithEscapes() {
    String text = "${join(\"\\\",\\\"\", values(var.developers))}";
    doTestRanges(text, 0, text.length());
  }

  @Test
  public void testNoInjection() {
    doTestRanges("$${}");
    doTestRanges("  $${}  ");
    doTestRanges("'$${}'");
    doTestRanges("\"$${}\"");
    doTestRanges("%%{}");
    doTestRanges("  %%{}  ");
    doTestRanges("'%%{}'");
    doTestRanges("\"%%{}\"");
  }

  @Test
  public void testMultilineInjection() {
    doTestRanges("${\n}", 0, 4);
    doTestRanges("  ${\n}  ", 2, 4);
    doTestRanges("'${\n}'", 1, 4);
    doTestRanges("\"${\n}\"", 1, 4);
  }

  @Test
  public void testClosingBraceInString() {
    doTestRanges("${\"}\"}", 0, 6);
    doTestRanges("${replace(\"}\", \"$\")}", 0, 20);
  }

  @Test
  public void testOneTemplate() {
    doTestRanges("%{}", 0, 3);
    doTestRanges("%{else}", 0, 7);
    doTestRanges("  %{}  ", 2, 3);
    doTestRanges("'%{}'", 1, 3);
    doTestRanges("\"%{}\"", 1, 3);
  }

  @Test
  public void testMixEscapingTemplate() {
    doTestRanges("$%{}", 1, 3);
    doTestRanges("  %${}  ", 3, 3);
    doTestRanges("'$%{}'", 2, 3);
    doTestRanges("\"%${}\"", 2, 3);
  }

  /**
   * @param range pairs of [start, length]
   */
  private static void doTestRanges(String text, int... range) {
    List<TextRange> expected = new ArrayList<>();
    for (int i = 0; i < range.length; i += 2) {
      int start = range[i];
      int end = start + range[i + 1];
      expected.add(new TextRange(start, end));
    }
    List<TextRange> actual = ILLanguageInjector.getILRangesInText(text, ILLanguageInjector.Type.ANY);
    assertThat(actual).containsExactlyInAnyOrderElementsOf(expected);
  }
}
