// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.refactoring;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled("the introduce variable refactoring needs an editor, the refactoring UI and the formatter, not available headless")
public class TfIntroduceVariableRefactoringTest extends BaseIntroduceVariableRefactoringTest {
  @Test
  public void testStringExpressionSimple() {
  }

  @Test
  public void testStringExpressionAll() {
  }

  @Test
  public void testStringExpressionAllAutodetect() {
  }

  @Test
  public void testStringExpressionCaret() {
  }
}
