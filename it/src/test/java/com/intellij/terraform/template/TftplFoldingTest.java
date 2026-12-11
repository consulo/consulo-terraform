package com.intellij.terraform.template;

import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import org.intellij.terraform.it.hil.HilItTestUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(HeadlessProjectExtension.class)
public class TftplFoldingTest {
  private static final String TEST_DATA_PATH = "terraform-template/folding/";

  @Test
  public void testIfFolding(CodeInsightTestFixture fixture) throws Exception {
    testFolding(fixture, "if.tftpl");
  }

  @Test
  public void testForFolding(CodeInsightTestFixture fixture) throws Exception {
    testFolding(fixture, "for.tftpl");
  }

  @Test
  public void testNestedFolding(CodeInsightTestFixture fixture) throws Exception {
    testFolding(fixture, "nested.tftpl");
  }

  private static void testFolding(CodeInsightTestFixture fixture, String fileName) throws Exception {
    String expected = HilItTestUtil.loadText(TEST_DATA_PATH + fileName);
    String text = expected.replaceAll("<fold text='[^']*'>", "").replace("</fold>", "");
    fixture.configureByText(fileName, text);
    assertEquals(expected, HilItTestUtil.getFoldingDescription(fixture));
  }
}
