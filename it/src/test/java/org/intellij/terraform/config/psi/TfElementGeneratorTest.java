// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.psi;

import consulo.application.ReadAction;
import consulo.document.util.TextRange;
import consulo.it.CodeInsightTestFixture;
import consulo.project.Project;
import consulo.util.lang.Pair;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementGenerator;
import org.intellij.terraform.hcl.psi.HCLElementGeneratorTest;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.HCLValue;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TfElementGeneratorTest extends HCLElementGeneratorTest {
  @Override
  protected HCLElementGenerator createElementGenerator(Project project) {
    return new TfElementGenerator(project);
  }

  @Test
  public void testCreateVariable(CodeInsightTestFixture fixture) {
    setUp(fixture);
    ReadAction.run(() -> {
      TfElementGenerator generator = (TfElementGenerator)myElementGenerator;
      HCLBlock element = generator.createVariable("name", Types.String, "\"42\"");
      assertEquals("name", element.getName());
      HCLObject object = element.getObject();
      assertNotNull(object);
      HCLProperty property = object.findProperty("default");
      assertNotNull(property);
      HCLValue value = (HCLValue)property.getValue();
      assertNotNull(value);
      assertTrue(value instanceof HCLStringLiteral);
      assertEquals("42", ((HCLStringLiteral)value).getValue());
    });
  }

  @Test
  public void testStringTestFragments(CodeInsightTestFixture fixture) {
    setUp(fixture);
    ReadAction.run(() -> {
      doStringFragmentsTest("literal", "literal");
      doStringFragmentsTest("a${\"b\"}c", "a", "${\\\"b\\\"}", "c");
      doStringFragmentsTest("a%{\"b\"}c", "a", "%{\\\"b\\\"}", "c");
    });
  }

  private void doStringFragmentsTest(String input, String... expected) {
    final HCLStringLiteral element = myElementGenerator.createStringLiteral(input, '"');
    final List<Pair<TextRange, String>> fragments = element.getTextFragments();
    assertEquals(Arrays.asList(expected), fragments.stream().map(it -> it.second).toList());
  }
}
