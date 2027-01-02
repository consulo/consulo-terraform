// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.codeinsight;

import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.it.HighlightFix;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.hil.inspection.HILUnresolvedReferenceInspection;
import org.intellij.terraform.it.hil.HilItTestUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(HeadlessProjectExtension.class)
public class AddVariableTest {
  private static final String TEST_DATA_PATH = "hil/codeinsight/add-variable/";

  @Test
  public void testSimpleVariable(CodeInsightTestFixture fixture) throws Exception {
    doSingleTest(fixture, "SimpleVariable");
  }

  private static void doSingleTest(CodeInsightTestFixture fixture, String testName) throws Exception {
    HilItTestUtil.enableInspections(fixture, HILUnresolvedReferenceInspection.class);
    fixture.configureByText("before" + testName + ".tf", HilItTestUtil.loadText(TEST_DATA_PATH + "before" + testName + ".tf"));
    HighlightFix fix = HilItTestUtil.findSingleFix(fixture, HCLLocalize.addvariablefixText("foobar").get());
    HilItTestUtil.applyFix(fixture, fix);
    String expected = HilItTestUtil.loadText(TEST_DATA_PATH + "after" + testName + ".tf").replace("<caret>", "");
    // consulo-it has no post-change reformat (CodeStyleInternalHelper): the generated block keeps the generator's
    // spacing ("default=\"\"") and no line break is added after it, so whitespace is not compared
    assertEquals(withoutWhitespace(expected), withoutWhitespace(HilItTestUtil.getText(fixture)));
  }

  private static String withoutWhitespace(String text) {
    return text.replaceAll("\\s+", "");
  }
}
