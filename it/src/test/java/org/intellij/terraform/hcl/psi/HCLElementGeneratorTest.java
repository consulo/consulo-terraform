// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi;

import consulo.application.ReadAction;
import consulo.document.util.TextRange;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.project.Project;
import consulo.util.lang.Pair;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(HeadlessProjectExtension.class)
public class HCLElementGeneratorTest {
  protected HCLElementGenerator myElementGenerator;

  protected void setUp(CodeInsightTestFixture fixture) {
    myElementGenerator = createElementGenerator(fixture.getProject());
  }

  protected HCLElementGenerator createElementGenerator(Project project) {
    return new HCLElementGenerator(project);
  }

  @Test
  public void testCreateIdentifier(CodeInsightTestFixture fixture) {
    setUp(fixture);
    ReadAction.run(() -> {
      final HCLIdentifier element = myElementGenerator.createIdentifier("id");
      assertEquals("id", element.getId());
      assertEquals("id", element.getName());
    });
  }

  @Test
  public void testCreateStringLiteral(CodeInsightTestFixture fixture) {
    setUp(fixture);
    ReadAction.run(() -> {
      final HCLStringLiteral element = myElementGenerator.createStringLiteral("literal", '"');
      assertEquals("literal", element.getValue());
      assertEquals("literal", element.getName());
      final List<Pair<TextRange, String>> fragments = element.getTextFragments();
      assertEquals(1, fragments.size());
      assertEquals("literal", fragments.iterator().next().second);
    });
  }

  @Test
  public void testCreateProperty(CodeInsightTestFixture fixture) {
    setUp(fixture);
    ReadAction.run(() -> {
      final HCLProperty element = myElementGenerator.createProperty("n", "'v'");
      assertEquals("n", element.getName());
      final HCLValue value = (HCLValue)element.getValue();
      assertNotNull(value);
      assertTrue(value instanceof HCLStringLiteral);
      HCLStringLiteral literal = (HCLStringLiteral)value;
      assertEquals("v", literal.getValue());
    });
  }

  @Test
  public void testCreateStringValue(CodeInsightTestFixture fixture) {
    setUp(fixture);
    ReadAction.run(() -> {
      HCLValue element = myElementGenerator.createValue("'v'");
//    assertEquals("v", element.getName());
      assertTrue(element instanceof HCLStringLiteral);
      HCLStringLiteral literal = (HCLStringLiteral)element;
      assertEquals("v", literal.getValue());
    });
  }

  @Test
  public void testCreateIdentifierValue(CodeInsightTestFixture fixture) {
    setUp(fixture);
    ReadAction.run(() -> {
      HCLValue element = myElementGenerator.createValue("id");
      assertTrue(element instanceof HCLIdentifier);
      assertEquals("id", ((HCLIdentifier)element).getId());
    });
  }

  @Test
  public void testCreateBooleanValue(CodeInsightTestFixture fixture) {
    setUp(fixture);
    ReadAction.run(() -> {
      HCLValue element = myElementGenerator.createValue("true");
      assertTrue(element instanceof HCLBooleanLiteral);
      assertTrue(((HCLBooleanLiteral)element).getValue());
      element = myElementGenerator.createValue("false");
      assertTrue(element instanceof HCLBooleanLiteral);
      assertFalse(((HCLBooleanLiteral)element).getValue());
    });
  }

  @Test
  public void testCreateNumericalValue(CodeInsightTestFixture fixture) {
    setUp(fixture);
    ReadAction.run(() -> {
      HCLValue element = myElementGenerator.createValue("42");
      assertTrue(element instanceof HCLNumberLiteral);
      Number value = ((HCLNumberLiteral)element).getValue();
      assertInstanceOf(Integer.class, value);
      assertEquals(42, value);
      element = myElementGenerator.createValue("42.0");
      assertTrue(element instanceof HCLNumberLiteral);
      value = ((HCLNumberLiteral)element).getValue();
      assertInstanceOf(Double.class, value);
      assertEquals(42.0, value);
    });
  }

  @Test
  public void testCreateObject(CodeInsightTestFixture fixture) {
    setUp(fixture);
    ReadAction.run(() -> {
      final HCLObject element = myElementGenerator.createObject("a=1");
      final HCLProperty property = element.findProperty("a");
      assertNotNull(property);
      assertEquals("a", property.getName());
    });
  }

  @Test
  public void testCreateBlock(CodeInsightTestFixture fixture) {
    setUp(fixture);
    ReadAction.run(() -> {
      HCLBlock element;
      element = myElementGenerator.createBlock("bbb");
      assertEquals("bbb", element.getName());
      assertEquals(1, element.getNameElements().length);
      assertInstanceOf(HCLIdentifier.class, element.getNameIdentifier());
      element = myElementGenerator.createBlock("b-b");
      assertEquals("b-b", element.getName());
      assertEquals(1, element.getNameElements().length);
      assertInstanceOf(HCLStringLiteral.class, element.getNameIdentifier());
      element = myElementGenerator.createBlock("0b");
      assertEquals("0b", element.getName());
      assertEquals(1, element.getNameElements().length);
      assertInstanceOf(HCLStringLiteral.class, element.getNameIdentifier());
    });
  }

  @Test
  public void testCreatePropertyKey(CodeInsightTestFixture fixture) {
    setUp(fixture);
    ReadAction.run(() -> {
      HCLExpression element;
      element = myElementGenerator.createPropertyKey("id.b");
      assertInstanceOf(HCLSelectExpression.class, element);
      assertEquals("id.b", element.getText());
      element = myElementGenerator.createPropertyKey("id");
      assertInstanceOf(HCLIdentifier.class, element);
      assertEquals("id", element.getText());
      element = myElementGenerator.createPropertyKey("\"id\"");
      assertInstanceOf(HCLStringLiteral.class, element);
      assertEquals("\"id\"", element.getText());
    });
  }
}
