// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.codeinsight;

import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.editor.inspection.InspectionTool;
import org.intellij.terraform.it.TfItTestUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

/**
 * Errors, warnings and weak warnings (no infos).
 */
@ExtendWith(HeadlessProjectExtension.class)
public class HCLLiteralAnnotatorTest {
  private static String getBasePath() {
    return "terraform/annotator/";
  }

  @Test
  public void testNumbers(CodeInsightTestFixture fixture) throws Exception {
    doTestHighlighting(fixture, "Numbers", false);
  }

  @Test
  public void testMethodCalls(CodeInsightTestFixture fixture) throws Exception {
    doTestHighlighting(fixture, "MethodCalls", false);
  }

  @Test
  public void testForEllipsis(CodeInsightTestFixture fixture) throws Exception {
    doTestHighlighting(fixture, "ForEllipsis", false);
  }

  @Test
  public void testHCL1StringKeys(CodeInsightTestFixture fixture) throws Exception {
    doTestHighlighting(fixture, "HCL1StringKeys", true);
  }

  @Test
  public void test324(CodeInsightTestFixture fixture) throws Exception {
    doTestHighlighting(fixture, "324", true);
  }

  @Test
  public void testProviderFunction(CodeInsightTestFixture fixture) throws Exception {
    doTestHighlighting(fixture, "ProviderFunction", true);
  }

  private static void doTestHighlighting(CodeInsightTestFixture fixture, String testName, boolean isTfFile) throws Exception {
    TfItTestUtil.enableInspections(fixture, List.<Class<? extends InspectionTool>>of());
    String fileName = testName + "." + (isTfFile ? "tf" : "hcl");
    TfItTestUtil.configureAndCheck(fixture, fileName, TfItTestUtil.loadText(getBasePath() + fileName));
  }
}
