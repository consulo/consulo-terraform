// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi;

import consulo.application.ReadAction;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;

import static org.intellij.terraform.hcl.psi.HCLPsiUtil.stripQuotes;
import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(HeadlessProjectExtension.class)
public class HCLPsiUtilTest {
  @Test
  public void testStripQuotes() {
    doTestStripQuotes("'a'", "a");
    doTestStripQuotes("\"b\"", "b");
    doTestStripQuotes("\"\\\"c\\\"\"", "\\\"c\\\"");
    doTestStripQuotes("'\"d\"'", "\"d\"");
    doTestStripQuotes("'${\"e\"}'", "${\"e\"}");
  }

  @Test
  public void testStripQuotesUnfinished() {
    doTestStripQuotes("'", "");
    doTestStripQuotes("\"", "");
    doTestStripQuotes("\\\"", "\\\"");
    doTestStripQuotes("'a", "a");
    doTestStripQuotes("\"b", "b");
    doTestStripQuotes("\"\\\"c\\\"", "\\\"c\\\"");
    doTestStripQuotes("'\\\"d\\\"", "\\\"d\\\"");
    doTestStripQuotes("\"'e'", "'e'");
    doTestStripQuotes("'${\"f\"}", "${\"f\"}");
  }

  @Test
  public void testGetIdentifierPsi(CodeInsightTestFixture fixture) throws Exception {
    PsiFile psiFile = fixture.configureByText("main.tf", """
      variable "instance_type" {
        description = "Type of EC2 instance"
        type        = string
      }

      data "aws_ami" "ubuntu" {
        most_recent = true
        owners      = ["099720109477"] # Canonical
      }

      locals {
        instance_name = "example-instance"
        tags = merge(var.instance_type, {
          "Name" = local.instance_name
        })
      }
      """);

    ReadAction.run(() -> {
      List<HCLBlock> blocks = new ArrayList<>();
      for (PsiElement child : psiFile.getChildren()) {
        if (child instanceof HCLBlock block) {
          blocks.add(block);
        }
      }
      checkIdentifierPsi("instance_type", blocks.get(0));
      checkIdentifierPsi("ubuntu", blocks.get(1));

      PsiElement hclObject = blocks.get(blocks.size() - 1).getLastChild();
      List<HCLProperty> locals = new ArrayList<>();
      for (PsiElement child : hclObject.getChildren()) {
        if (child instanceof HCLProperty property) {
          locals.add(property);
        }
      }
      checkIdentifierPsi("instance_name", locals.get(0));
      checkIdentifierPsi("tags", locals.get(locals.size() - 1));
    });
  }

  private static void doTestStripQuotes(String input, String expected) {
    assertEquals(expected, stripQuotes(input));
  }

  private static void checkIdentifierPsi(String expected, HCLElement actual) {
    PsiElement identifier = HCLPsiUtil.getIdentifierPsi(actual);
    assertEquals(expected, identifier == null ? null : trimQuotes(identifier.getText()));
  }

  private static String trimQuotes(String text) {
    int start = 0;
    int end = text.length();
    while (start < end && text.charAt(start) == '"') start++;
    while (end > start && text.charAt(end - 1) == '"') end--;
    return text.substring(start, end);
  }
}
