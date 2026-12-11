// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.refactoring;

import consulo.application.ReadAction;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.psi.PsiFile;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hil.inspection.HILConvertToHCLInspection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ExtendWith(HeadlessProjectExtension.class)
public class ConvertHILToHCLTest {

  protected void doTest(CodeInsightTestFixture fixture, String input, String expected) throws Exception {
    PsiFile file = fixture.configureByText("a.tf", "a=\"" + input + "\"");
    String actual = ReadAction.compute(() -> {
      HCLProperty property = (HCLProperty)file.getFirstChild();
      assertNotNull(property);
      HCLStringLiteral literal = (HCLStringLiteral)property.getValue();
      assertNotNull(literal);
      HCLExpression value = HILConvertToHCLInspection.ConvertToHCLFix.getReplacementValue(fixture.getProject(), literal);
      return value.getText();
    });
    assertEquals(expected, actual);
  }

  @Test
  public void testSimpleSum(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "${a+b}", "a+b");
  }

  @Test
  public void testSelectNumberFromList(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "${outer.list.0.inner}", "outer.list[0].inner");
  }

  @Test
  public void testSelectSplatFromList(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "${google_compute_instance.main.*.name}", "google_compute_instance.main.*.name");
  }

  @Test
  public void testListIndexing(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "${google_compute_instance.main.name[count.index]}", "google_compute_instance.main.name[count.index]");
  }

  @Test
  public void testTemplate(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "Hello, %{ if var.name != \"\"}${var.name}%{else}unnamed%{endif}!", "\"Hello, %{ if var.name != \"\"}${var.name}%{else}unnamed%{endif}!\"");
  }

  @Test
  public void testNotTemplate(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "Hello, %%{ if var.name != \"\"}${var.name}", "\"Hello, %%{ if var.name != \"\"}\" + var.name");
  }

  @Test
  public void testPropertyKeyWithReference(CodeInsightTestFixture fixture) throws Exception {
    String input = "a = { \"${var.foo}\": \"bar\" }";
    PsiFile file = fixture.configureByText("a.tf", input);
    String actual = ReadAction.compute(() -> {
      HCLProperty p1 = (HCLProperty)file.getFirstChild();
      assertNotNull(p1);
      HCLObject object = (HCLObject)p1.getValue();
      assertNotNull(object);
      HCLProperty property = object.getPropertyList().iterator().next();
      assertNotNull(property);
      HCLStringLiteral literal = (HCLStringLiteral)property.getNameElement();
      assertNotNull(literal);
      HCLExpression value = HILConvertToHCLInspection.ConvertToHCLFix.getReplacementValue(fixture.getProject(), literal);
      return value.getText();
    });
    assertEquals("(var.foo)", actual);
  }
}
