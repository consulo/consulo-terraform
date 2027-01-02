// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.inspection;

import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.it.HighlightFix;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.it.hil.HilItTestUtil;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(HeadlessProjectExtension.class)
public class HCLSimplifyExpressionTest {

  @Test
  public void testSimplifyExistingExpression(CodeInsightTestFixture fixture) throws Exception {
    String message = HCLLocalize.hclSimplifyExpressionInspectionCouldBeReplacedWithListIndexingMessage().get();
    fixture.configureByText("main.tf", """
      variable "instance_types" {
        type        = list(string)
        default     = ["t2.micro", "t2.small", "t2.medium", "t2.large"]
      }

      variable "index" {
        type        = number
        default     = 2
      }

      output "selected_instance_type" {
        description = "The selected instance type from the list"
        value       = <weak_warning descr="%s">elem<caret>ent(var.instance_types, var.index)</weak_warning>
      }
      """.formatted(message));
    HilItTestUtil.enableInspections(fixture, HCLSimplifyExpressionInspection.class);
    HilItTestUtil.checkHighlighting(fixture);
    HighlightFix fix = HilItTestUtil.findSingleFix(fixture, getReplaceWithListIndexingQuickFixText());
    // the fix asks FileModificationService (consulo.ide.impl, not headless) before it changes the file
    Assumptions.assumeTrue(HilItTestUtil.isFileModificationServiceAvailable(fixture),
                           "FileModificationService is not bound in consulo-it: the fix can't be applied");
    HilItTestUtil.applyFix(fixture, fix);
    assertEquals("""
      variable "instance_types" {
        type        = list(string)
        default     = ["t2.micro", "t2.small", "t2.medium", "t2.large"]
      }

      variable "index" {
        type        = number
        default     = 2
      }

      output "selected_instance_type" {
        description = "The selected instance type from the list"
        value       = var.instance_types[var.index]
      }
      """, HilItTestUtil.getText(fixture));
  }

  @Test
  public void testDoNotSuggestFixForComplexExpression(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("main.tf", """
      output "selected_list_element" {
        description = "The selected instance type from the list using custom element2 function"
        value       = elem<caret>ent(["a", "b", "c"], length(["a", "b", "c"])-1)
      }
      """);
    HilItTestUtil.enableInspections(fixture, HCLSimplifyExpressionInspection.class);
    HilItTestUtil.checkHighlighting(fixture);
    assertTrue(HilItTestUtil.findFixesAtCaret(fixture, getReplaceWithListIndexingQuickFixText()).isEmpty());
  }

  private static String getReplaceWithListIndexingQuickFixText() {
    return HCLLocalize.hclSimplifyExpressionInspectionReplaceWithListIndexingQuickFixText().get();
  }
}
