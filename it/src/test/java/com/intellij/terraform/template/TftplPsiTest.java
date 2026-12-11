package com.intellij.terraform.template;

import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.it.hil.HilItTestUtil;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * {@code TftplTemplatePsiTest} of the original test suite.
 */
@ExtendWith(HeadlessProjectExtension.class)
public class TftplPsiTest {
  static final String dollar = "$";

  @Test
  public void testNoHighlightingErrorsInLoopAndHCLDataLanguage(CodeInsightTestFixture fixture) throws Exception {
    String text = """
      %{ for variable in provided_variables ~}
      resource "aws_instance" "demo_$dollar{variable}" {}
      %{ endfor ~}""".replace("$dollar", dollar);
    fixture.configureByText("example.tftpl", text);
    TftplTestUtils.withDataLanguageForFile(fixture, "example.tftpl", text, HCLLanguage.INSTANCE, () -> {
      HilItTestUtil.checkHighlighting(fixture, true, false, true);
    });
  }

  @Test
  public void testNoHighlightingErrorsInIfExpressionAndHCLDataLanguage(CodeInsightTestFixture fixture) throws Exception {
    String text = """
      %{ if variable == 42 || 5 > 3 ~}
      resource "if_branch" "demo" {}
      %{~ else ~}
      resource "else_branch" "demo" {}
      %{~ endif }""";
    fixture.configureByText("example.tftpl", text);
    TftplTestUtils.withDataLanguageForFile(fixture, "example.tftpl", text, HCLLanguage.INSTANCE, () -> {
      HilItTestUtil.checkHighlighting(fixture, true, false, true);
    });
  }

  @Test
  @Disabled("the JSON plugin (consulo.json) is not on the test classpath")
  public void testIfExpressionsWithJSONDataLanguage(CodeInsightTestFixture fixture) throws Exception {
  }

  @Test
  @Disabled("the JSON plugin (consulo.json) is not on the test classpath")
  public void testDetectDataLanguageByCompositeExtension(CodeInsightTestFixture fixture) throws Exception {
  }
}
