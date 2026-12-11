// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.findUsages;

import consulo.application.ReadAction;
import consulo.document.Document;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.editor.highlight.ReadWriteAccessDetector;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiReference;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.it.TfItTestUtil;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@ExtendWith(HeadlessProjectExtension.class)
public class HclReadWriteAccessDetectorTest {
  @Test
  public void testVariableAccessUsages(CodeInsightTestFixture fixture) throws Exception {
    PsiFile variables = fixture.addFileToProject("src/modules/app/variables.tf", """
      variable "bucket_name" {
        type = string
      }
      """);
    fixture.addFileToProject("src/modules/app/usage.tf", """
      resource "aws_s3_bucket" "this" {
        bucket = var.bucket_name
      }
      output "name" {
        value = var.bucket_name
      }
      """);

    fixture.addFileToProject("src/main.tf", """
      module "app" {
        source      = "./modules/app"
        bucket_name = "example"
      }
      """);

    HCLBlock variableBlock = findHclBlockInFile(variables, "variable", "bucket_name");
    assertAccess(fixture, """
      main.tf: bucket_name = "example" -> Write
      usage.tf: bucket = var.bucket_name -> Read
      usage.tf: value = var.bucket_name -> Read""", variableBlock);
  }

  @Test
  public void testLocalAccessUsages(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("simple.tf", """
      locals {
        pre<caret>fix = "some_prefix"
      }
      output "echo" {
        value = local.prefix
      }
      """);

    assertAccess(fixture, "simple.tf: value = local.prefix -> Read", TfItTestUtil.getElementAtCaret(fixture));
  }

  @Test
  public void testResourceAccessUsages(CodeInsightTestFixture fixture) throws Exception {
    PsiFile config = fixture.configureByText("simple.tf", """
      resource "aws_s3_bucket" "this" {
        bucket = "some_bucket"
      }
      output "arn" {
        value = aws_s3_bucket.this.arn
      }
      """);

    HCLBlock resourceBlock = findHclBlockInFile(config, "resource", "this");
    assertAccess(fixture, "simple.tf: value = aws_s3_bucket.this.arn -> Read", resourceBlock);
  }

  @Test
  public void testDataSourceAccessUsages(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("simple.tf", """
      data "aws_ami" "ubu<caret>ntu" {
        most_recent = true
      }
      output "id" {
        value = data.aws_ami.ubuntu.id
      }
      """);

    assertAccess(fixture, "simple.tf: value = data.aws_ami.ubuntu.id -> Read", TfItTestUtil.getElementAtCaret(fixture));
  }

  @Test
  public void testUnknownTargetStaysUnclassified(CodeInsightTestFixture fixture) throws Exception {
    PsiFile config = fixture.configureByText("simple.tf", """
      resource "aws_s3_bucket" "this" {
        bucket = "b"
      }
      """);

    ReadAction.run(() -> {
      HCLProperty property = PsiTreeUtil.findChildrenOfType(config, HCLProperty.class).stream()
        .filter(it -> "bucket".equals(it.getName())).findFirst().orElseThrow();
      assertNull(getReadWriteAccess(new PsiElement[]{property}, property));
    });
  }

  /**
   * The access of the first detector that accepts all the primary elements.
   */
  private static ReadWriteAccessDetector.@Nullable Access getReadWriteAccess(PsiElement[] primaryElements, PsiElement element) {
    for (ReadWriteAccessDetector detector : ReadWriteAccessDetector.EP_NAME.getExtensionList()) {
      boolean all = true;
      for (PsiElement primaryElement : primaryElements) {
        if (!detector.isReadWriteAccessible(primaryElement)) {
          all = false;
          break;
        }
      }
      if (all) {
        return detector.getExpressionAccess(element);
      }
    }
    return null;
  }

  private static void assertAccess(CodeInsightTestFixture fixture, String expected, PsiElement target) {
    List<PsiReference> usages = TfItTestUtil.findUsages(target);
    String accessReport = ReadAction.compute(() -> {
      List<String> lines = new ArrayList<>();
      for (PsiReference usage : usages) {
        PsiElement element = usage.getElement();
        ReadWriteAccessDetector.Access access = getReadWriteAccess(new PsiElement[]{target}, element);
        lines.add(describe(fixture, element) + " -> " + (access == null ? "unclassified" : access));
      }
      lines.sort(null);
      return String.join("\n", lines);
    });

    assertEquals(expected, accessReport);
  }

  private static String describe(CodeInsightTestFixture fixture, PsiElement element) {
    PsiFile file = element.getContainingFile();
    Document document = PsiDocumentManager.getInstance(fixture.getProject()).getDocument(file);
    if (document == null) {
      throw new AssertionError("Document not found for file: " + file.getName());
    }
    return file.getName() + ": " + TfItTestUtil.lineText(document, element.getTextRange().getStartOffset()).trim();
  }

  private static HCLBlock findHclBlockInFile(PsiFile file, String type, String name) {
    return ReadAction.compute(() -> {
      for (PsiElement child : file.getChildren()) {
        if (child instanceof HCLBlock block && type.equals(UtilKt.getNameElementUnquoted(block, 0)) && name.equals(block.getName())) {
          return block;
        }
      }
      throw new AssertionError("no " + type + " " + name);
    });
  }
}
