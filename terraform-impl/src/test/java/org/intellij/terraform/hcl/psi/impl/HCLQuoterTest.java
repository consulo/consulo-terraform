// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class HCLQuoterTest {
  @Test
  public void testUnquote() {
    doUnquoteTest("\"\"", "");
    doUnquoteTest("\"a\"", "a");
    doUnquoteTest("\"\\120\"", "P");
    doUnquoteTest("\"\\X50\"", "P");
    doUnquoteTest("\"\\u0050\"", "P");
    doUnquoteTest("\"\\U00000050\"", "P");
    doUnquoteTest("\"\\\"x\\\"\"", "\"x\"");

    doUnquoteTest("\"${join(\"\\\\\",\\\\\"\", values(var.developers))}\"", "${join(\"\\\",\\\"\", values(var.developers))}");
  }

  @Test
  public void testUnquoteSafely() {
    doUnquoteTest("\"\"", "", true);
    doUnquoteTest("\"a\"", "a", true);
    doUnquoteTest("\"\\129\"", "\\129", true);
    doUnquoteTest("\"\\XR0\"", "\\XR0", true);
    doUnquoteTest("\"\\u050\"", "\\u050", true);
    doUnquoteTest("\"\\uR50\"", "\\uR50", true);
    doUnquoteTest("\"\\U00050\"", "\\U00050", true);
    doUnquoteTest("\"\\U00R00050\"", "\\U00R00050", true);
    doUnquoteTest("\"\\'\"", "\\'", true);
    doUnquoteTest("\"\\\"\"", "\"", true);
  }

  @Test
  public void testFailedUnquote() {
    doFailedUnquoteTest("\"\\129\"");
    doFailedUnquoteTest("\"\\XR0\"");
    doFailedUnquoteTest("\"\\uR050\"");
    doFailedUnquoteTest("\"\\u050\"");
    doFailedUnquoteTest("\"\\U00R00050\"");
    doFailedUnquoteTest("\"\\U00050\"");
    doFailedUnquoteTest("\"\\'\"");
  }

  @Test
  public void testEscape() {
    doEscapeTest("", "");
    doEscapeTest("aba", "aba");
    doEscapeTest("a\nb", "a\\nb");
    doEscapeTest("a\tb", "a\\tb");
    doEscapeTest("a\rb", "a\\rb");
    doEscapeTest("a\"b", "a\\\"b");
    doEscapeTest("a\uE000b", "a\\uE000b");
    doEscapeTest("a\\nb", "a\\\\nb");
    doEscapeTest("a/b", "a/b");
  }

  @Test
  public void testEscape_Interpolation() {
    doEscapeTest("${}", "${}");
    doEscapeTest("${baz}", "${baz}");
    doEscapeTest("$${baz}", "$${baz}");
    doEscapeTest("${\"\"}", "${\"\"}");
    doEscapeTest(" %{\\\"}", " %{\\\\\"}");
    doEscapeTest("${\\\"}", "${\\\\\"}");
    doEscapeTest("{\\\"}", "{\\\\\\\"}");
    doEscapeTest("$${\\\"}", "$${\\\\\\\"}");
    doEscapeTest("${\"a/b\"}", "${\"a/b\"}");
  }

  private void doUnquoteTest(String text, String expected) {
    doUnquoteTest(text, expected, false);
  }

  private void doUnquoteTest(String text, String expected, boolean safe) {
    String unquote = HCLQuoter.unquote(text, true, safe);
    Assertions.assertEquals(expected, unquote);
  }

  private void doEscapeTest(String text, String expected) {
    String unquote = HCLQuoter.escape(text);
    Assertions.assertEquals(expected, unquote);
  }

  private void doFailedUnquoteTest(String text) {
    try {
      HCLQuoter.unquote(text);
      Assertions.fail("Exception expected for input " + text);
    }
    catch (AssertionError e) {
      throw e;
    }
    catch (Exception e) {
    }
  }
}
