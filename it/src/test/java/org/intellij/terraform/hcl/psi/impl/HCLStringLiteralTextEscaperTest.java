// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import consulo.application.ReadAction;
import consulo.document.util.TextRange;
import consulo.it.HeadlessProjectExtension;
import consulo.project.Project;
import org.intellij.terraform.hcl.psi.HCLElementGenerator;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

@ExtendWith(HeadlessProjectExtension.class)
public class HCLStringLiteralTextEscaperTest {
  protected HCLElementGenerator myElementGenerator;

  @BeforeEach
  public void setUp(Project project) {
    myElementGenerator = createElementGenerator(project);
  }

  protected HCLElementGenerator createElementGenerator(Project project) {
    return new HCLElementGenerator(project);
  }

  @Test
  public void testRelevantRange() {
    doTestRelevantRange("\"\"", TextRange.from(1, 0));
    doTestRelevantRange("\"x\"", TextRange.from(1, 1));
    doTestRelevantRange("\"aba\"", TextRange.from(1, 3));
    doTestRelevantRange("\"a\\\"b\"", TextRange.from(1, 4));
    doTestRelevantRange("\"a\\\\\"", TextRange.from(1, 3));
  }

  @Test
  public void testDecodeSuccessfully() throws Exception {
    doTestDecode("\"\"", TextRange.from(1, 0), "", 0);
    doTestDecode("\"ab\"", TextRange.from(1, 2), "ab", 0, 1, 2);
    doTestDecode("\"\\\"\"", TextRange.from(1, 2), "\"", 0, 2, 0);
    doTestDecode("\"\\\\\"", TextRange.from(1, 2), "\\", 0, 2, 0);
  }

  @Test
  public void testOffsetInHost() {
    doTestOffsetInHost("\"ab\"", 1, 2, 3);
    doTestOffsetInHost("\"\\\"\"", 1, 3);
    doTestOffsetInHost("\"\\t\"", 1, 3);
    doTestOffsetInHost("\"\"", 1);
    doTestOffsetInHost("\"\\\\b\"", 1, 3, 4);
    doTestOffsetInHost("\"\\\\\"", 1, 3);
  }

  protected void doTestDecode(String text, TextRange range, String expected, int... offsets) throws Exception {
    ReadAction.compute(() -> {
      doTestDecodeImpl(text, range, expected, offsets);
      return null;
    });
  }

  private void doTestDecodeImpl(String text, TextRange range, String expected, int... offsets) throws Exception {
    HCLStringLiteralMixin literal = myElementGenerator.createValue(text);
    HCLStringLiteralTextEscaper escaper = (HCLStringLiteralTextEscaper)literal.createLiteralTextEscaper();
    TextRange relevantTextRange = escaper.getRelevantTextRange();
    Assertions.assertTrue(range.intersects(relevantTextRange), "Range " + range + " should lay inside relevant range " + relevantTextRange);
    StringBuilder out = new StringBuilder();
    boolean decode = escaper.decode(range, out);
    Assertions.assertTrue(decode, "Successfully decoded");
    Assertions.assertArrayEquals(offsets, getSourceOffsets(escaper));
    Assertions.assertEquals(expected, out.toString());
  }

  protected void doTestOffsetInHost(String text, int... offsets) {
    ReadAction.run(() -> doTestOffsetInHostImpl(text, offsets));
  }

  private void doTestOffsetInHostImpl(String text, int... offsets) {
    HCLStringLiteralMixin literal = myElementGenerator.createValue(text);
    HCLStringLiteralTextEscaper escaper = (HCLStringLiteralTextEscaper)literal.createLiteralTextEscaper();
    TextRange range = escaper.getRelevantTextRange();
    StringBuilder out = new StringBuilder();
    boolean decode = escaper.decode(range, out);
    Assertions.assertTrue(decode, "Successfully decoded");

    List<Integer> calculated = new ArrayList<>();
    for (int i = 0; i <= out.length(); i++) {
      calculated.add(escaper.getOffsetInHost(i, range));
    }
    List<Integer> expected = new ArrayList<>();
    for (int offset : offsets) {
      expected.add(offset);
    }
    Assertions.assertEquals(expected, calculated);
  }

  protected void doTestRelevantRange(String text, TextRange expected) {
    ReadAction.run(() -> doTestRelevantRangeImpl(text, expected));
  }

  private void doTestRelevantRangeImpl(String text, TextRange expected) {
    HCLStringLiteralMixin literal = myElementGenerator.createValue(text);
    HCLStringLiteralTextEscaper escaper = (HCLStringLiteralTextEscaper)literal.createLiteralTextEscaper();
    Assertions.assertEquals(expected, escaper.getRelevantTextRange());
  }

  private static int[] getSourceOffsets(HCLStringLiteralTextEscaper escaper) throws Exception {
    Field field = HCLStringLiteralTextEscaper.class.getDeclaredField("outSourceOffsets");
    field.setAccessible(true);
    Object value = field.get(escaper);
    return (int[])value;
  }
}
