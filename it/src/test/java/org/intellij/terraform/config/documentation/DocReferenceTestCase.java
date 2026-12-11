// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.documentation;

import consulo.application.ReadAction;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiPolyVariantReference;
import consulo.language.psi.PsiReference;
import consulo.language.psi.ResolveResult;
import org.intellij.terraform.it.TfItTestUtil;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * No editor actions headless: the targets of "go to declaration" are the targets the reference at the caret resolves
 * to (none at a declaration, where no reference resolves).
 */
@ExtendWith(HeadlessProjectExtension.class)
public class DocReferenceTestCase {
  @Test
  @Disabled("depends on the bundled provider schemas (docker), not bundled: the documentation needs known resource types")
  public void testCorrectDocReferencesPresent() {
  }

  @Test
  public void testDocReferenceDoesntBreakVarDeclaration(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("main.tf", """
      variable "fo<caret>o" {
        type = string
      }       \s
      resource "docker_container" "foo" {
        image = "nginx:latest"
        name  = var.foo
      }
      import {
        id = "875c4869a54412110fe2d5daa0673b423e5cbeb58482869c90689333c5be6578"
        to = docker_container.foo
      }
      output "foo" {
        value       = docker_container.foo.container_logs
        description = var.foo
      }
      """);
    checkUsages(fixture);
    assertEquals(0, findAllTargetElements(fixture).size());
  }

  @Test
  public void testDocReferenceDoesntBreakVarReference(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("main.tf", """
      variable "foo" {
        type = string
      }       \s
      resource "docker_container" "foo" {
        image = "nginx:latest"
        name  = var.foo
      }
      import {
        id = "875c4869a54412110fe2d5daa0673b423e5cbeb58482869c90689333c5be6578"
        to = docker_container.foo
      }
      output "foo" {
        value       = docker_container.foo.container_logs
        description = var.fo<caret>o
      }
      """);
    checkUsages(fixture);
    List<PsiElement> targetElements = findAllTargetElements(fixture);
    assertEquals(1, targetElements.size());
    assertEquals("""
      variable "foo" {
        type = string
      }""", ReadAction.compute(() -> targetElements.get(0).getText()));
  }

  @Test
  public void testDocReferenceDoesntBreakBlockDeclaration(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("main.tf", """
      variable "foo" {
        type = string
      }       \s
      resource "docker_container" "f<caret>oo" {
        image = "nginx:latest"
        name  = var.foo
      }
      import {
        id = "875c4869a54412110fe2d5daa0673b423e5cbeb58482869c90689333c5be6578"
        to = docker_container.foo
      }
      output "foo" {
        value       = docker_container.foo.container_logs
        description = var.foo
      }
      """);
    checkUsages(fixture);
    assertEquals(0, findAllTargetElements(fixture).size());
  }

  @Test
  public void testDocReferenceDoesntBreakBlockReference(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("main.tf", """
      variable "foo" {
        type = string
      }       \s
      resource "docker_container" "foo" {
        image = "nginx:latest"
        name  = var.foo
      }
      import {
        id = "875c4869a54412110fe2d5daa0673b423e5cbeb58482869c90689333c5be6578"
        to = docker_container.fo<caret>o
      }
      output "foo" {
        value       = docker_container.foo.container_logs
        description = var.foo
      }
      """);
    checkUsages(fixture);
    List<PsiElement> targetElements = findAllTargetElements(fixture);
    assertEquals(1, targetElements.size());
    assertEquals("""
      resource "docker_container" "foo" {
        image = "nginx:latest"
        name  = var.foo
      }""", ReadAction.compute(() -> targetElements.get(0).getText()));
  }

  private static void checkUsages(CodeInsightTestFixture fixture) {
    PsiElement elementAtCaret = TfItTestUtil.getElementAtCaret(fixture);
    List<PsiReference> findUsages = TfItTestUtil.findUsages(elementAtCaret);
    assertEquals(2, findUsages.size());
    ReadAction.run(() -> {
      for (PsiReference usage : findUsages) {
        assertEquals("foo", usage.getElement().getText());
      }
    });
  }

  /**
   * The targets of the reference at the caret.
   */
  private static List<PsiElement> findAllTargetElements(CodeInsightTestFixture fixture) {
    int offset = fixture.getExpectedHighlightingData().getCaretOffset();
    PsiFile file = fixture.getFile();
    return ReadAction.compute(() -> {
      List<PsiElement> targets = new ArrayList<>();
      PsiReference reference = file.findReferenceAt(offset);
      if (reference instanceof PsiPolyVariantReference polyVariantReference) {
        for (ResolveResult result : polyVariantReference.multiResolve(false)) {
          if (result.getElement() != null) {
            targets.add(result.getElement());
          }
        }
      }
      else if (reference != null && reference.resolve() != null) {
        targets.add(reference.resolve());
      }
      return targets;
    });
  }
}
