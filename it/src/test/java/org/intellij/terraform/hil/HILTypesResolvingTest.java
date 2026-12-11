// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

import consulo.application.ReadAction;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileFactory;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.hil.psi.ILExpression;
import org.intellij.terraform.hil.psi.TypeCachedValueProvider;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ExtendWith(HeadlessProjectExtension.class)
public class HILTypesResolvingTest {
  @Test
  public void testExpressionHolder(CodeInsightTestFixture fixture) {
    doTypeResolveTest(fixture, "${}", Types.Any);
    doTypeResolveTest(fixture, "${1}", Types.Number);
    doTypeResolveTest(fixture, "${\"text\"}", Types.String);
  }

  @Test
  public void testSimpleLiterals(CodeInsightTestFixture fixture) {
    doTypeResolveTest(fixture, "1", Types.Number);
    doTypeResolveTest(fixture, "1.0", Types.Number);
    doTypeResolveTest(fixture, "true", Types.Boolean);
    doTypeResolveTest(fixture, "false", Types.Boolean);
    doTypeResolveTest(fixture, "\"\"", Types.String);
    doTypeResolveTest(fixture, "\"string\"", Types.String);
  }

  @Test
  public void testUnaryExpression(CodeInsightTestFixture fixture) {
    doTypeResolveTest(fixture, "!true", Types.Boolean);
    doTypeResolveTest(fixture, "!false", Types.Boolean);
    doTypeResolveTest(fixture, "!!true", Types.Boolean);
    doTypeResolveTest(fixture, "!!false", Types.Boolean);

    doTypeResolveTest(fixture, "-1", Types.Number);
    doTypeResolveTest(fixture, "+1", Types.Number);
    // TODO: Should we allow that: ?
    doTypeResolveTest(fixture, "--1", Types.Number);
    doTypeResolveTest(fixture, "++1", Types.Number);

    // Unfinished
    doTypeResolveTest(fixture, "true || ", Types.Boolean);
  }

  @Test
  public void testBinaryLogicalExpression(CodeInsightTestFixture fixture) {
    doTypeResolveTest(fixture, "true || false", Types.Boolean);
    doTypeResolveTest(fixture, "true && true", Types.Boolean);

    // Unfinished
    doTypeResolveTest(fixture, "true || ", Types.Boolean);
  }

  @Test
  public void testBinaryArithmeticalExpression(CodeInsightTestFixture fixture) {
    doTypeResolveTest(fixture, "1 + 1", Types.Number);
    doTypeResolveTest(fixture, "1 - 1", Types.Number);
    doTypeResolveTest(fixture, "5 * 2", Types.Number);
    doTypeResolveTest(fixture, "10 / 2", Types.Number);
    doTypeResolveTest(fixture, "10 % 5", Types.Number);
    doTypeResolveTest(fixture, "1 + 1.0", Types.Number);
    doTypeResolveTest(fixture, "1 - 1.0", Types.Number);
    doTypeResolveTest(fixture, "5 * 2.0", Types.Number);
    doTypeResolveTest(fixture, "10 / 2.0", Types.Number);

    doTypeResolveTest(fixture, "1 + 1 * 2", Types.Number);

    // Unfinished
    doTypeResolveTest(fixture, "1 + ", Types.Number);
  }

  @Test
  public void testBinaryNumericalCompareExpression(CodeInsightTestFixture fixture) {
    doTypeResolveTest(fixture, "1 < 2", Types.Boolean);
    doTypeResolveTest(fixture, "1 > 2", Types.Boolean);
    doTypeResolveTest(fixture, "1 <= 2", Types.Boolean);
    doTypeResolveTest(fixture, "1 >= 2", Types.Boolean);

    // Unfinished
    doTypeResolveTest(fixture, "1 >= ", Types.Boolean);
  }

  @Test
  public void testBinaryEqualsExpression(CodeInsightTestFixture fixture) {
    doTypeResolveTest(fixture, "1 == 1", Types.Boolean);
    doTypeResolveTest(fixture, "1 != 2", Types.Boolean);
    doTypeResolveTest(fixture, "true == false", Types.Boolean);
    doTypeResolveTest(fixture, "true != false", Types.Boolean);
    doTypeResolveTest(fixture, "1 == \"1\"", Types.Boolean);
    doTypeResolveTest(fixture, "1 != \"1\"", Types.Boolean);
    doTypeResolveTest(fixture, "\"1\" == \"1\"", Types.Boolean);
    doTypeResolveTest(fixture, "\"1\" != \"2\"", Types.Boolean);

    // Unfinished
    doTypeResolveTest(fixture, "1 == ", Types.Boolean);
  }

  @Test
  public void testConditionalExpression(CodeInsightTestFixture fixture) {
    doTypeResolveTest(fixture, "true?true:false", Types.Boolean);
    doTypeResolveTest(fixture, "true?1:2", Types.Number);
    doTypeResolveTest(fixture, "true?\"1\":\"2\"", Types.String);

    // Weird type conversion:
    doTypeResolveTest(fixture, "true?1:\"2\"", Types.Number); // False converted to type of true
    doTypeResolveTest(fixture, "true?\"1\":2", Types.Number); // True converted to type of false since true type is string

    // Unfinished
    doTypeResolveTest(fixture, "true?:", null);
    doTypeResolveTest(fixture, "true?1:", Types.Number);
    doTypeResolveTest(fixture, "true?:1", Types.Number);
  }

  @Test
  public void testParenthesesAroundSimpleExpressions(CodeInsightTestFixture fixture) {
    doTypeResolveTest(fixture, "()", Types.Any);
    doTypeResolveTest(fixture, "(\"\")", Types.String);
    doTypeResolveTest(fixture, "(1)", Types.Number);
    doTypeResolveTest(fixture, "(true)", Types.Boolean);
  }

  @Test
  public void testParenthesesAroundComplexExpressions(CodeInsightTestFixture fixture) {
    doTypeResolveTest(fixture, "(1 + 1)", Types.Number);
    doTypeResolveTest(fixture, "(1 == 1)", Types.Boolean);
    doTypeResolveTest(fixture, "(true || false)", Types.Boolean);
  }

  private static void doTypeResolveTest(CodeInsightTestFixture fixture, String text, @Nullable HclType expected) {
    String fileText = !text.startsWith("${") && !text.endsWith("}") ? "${" + text + "}" : text;
    ReadAction.run(() -> {
      PsiFile psiFile = PsiFileFactory.getInstance(fixture.getProject()).createFileFromText("a.hil", HILFileType.INSTANCE, fileText);
      assertEquals(HILLanguage.INSTANCE, psiFile.getLanguage());
      PsiElement root = psiFile.getFirstChild();
      assertNotNull(root);
      assertThat(root).isInstanceOf(ILExpression.class);
      HclType type = TypeCachedValueProvider.getType((ILExpression)root);
      assertEquals(expected, type, fileText);
    });
  }
}
