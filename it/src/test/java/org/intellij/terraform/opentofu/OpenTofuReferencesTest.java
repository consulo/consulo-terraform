// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu;

import consulo.application.ReadAction;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.psi.PsiElement;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.it.hil.HilItTestUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(HeadlessProjectExtension.class)
public class OpenTofuReferencesTest {

  @Test
  public void testEncryptionMethodProviderReference(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("main.tofu", """
      terraform {
        encryption {
          key_provider "some_key_provider" "some_name" {
          }

          method "some_method" "some_method_name" {
            keys = key_provider.some_key_provider.s<caret>ome_name
          }

          state {
            method = method.some_method.some_method_name
          }

          plan {
            method = method.some_method.some_method_name
          }
        }
      }""");
    PsiElement psiElement = HilItTestUtil.getElementAtCaret(fixture);
    assertTrue(psiElement instanceof HCLBlock);
    HCLBlock block = (HCLBlock)psiElement;
    ReadAction.run(() -> {
      assertNotNull(block.getObject());
      assertEquals("some_key_provider", UtilKt.getNameElementUnquoted(block, 1));
      assertEquals("some_name", UtilKt.getNameElementUnquoted(block, 2));
    });
  }

  @Test
  public void testEncryptionStateMethodReference(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("main.tofu", """
      terraform {
        encryption {
          key_provider "some_key_provider" "some_name" {
          }

          method "some_method" "some_method_name" {
            keys = key_provider.some_key_provider.some_name
          }

          state {
            method = method.some_method.some_me<caret>thod_name
          }

          plan {
            method = method.some_method.some_method_name
          }
        }
      }""");
    PsiElement psiElement = HilItTestUtil.getElementAtCaret(fixture);
    assertTrue(psiElement instanceof HCLBlock);
    HCLBlock block = (HCLBlock)psiElement;
    ReadAction.run(() -> {
      assertNotNull(block.getObject());
      assertEquals("some_method", UtilKt.getNameElementUnquoted(block, 1));
      assertEquals("some_method_name", UtilKt.getNameElementUnquoted(block, 2));
    });
  }

  @Test
  public void testEncryptionStateFallbackMethodReference(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("main.tofu", """
      terraform {
        encryption {
          key_provider "some_key_provider" "some_name" {
          }

          method "unencrypted" "migrate" {}

          method "some_method" "some_method_name" {
            keys = key_provider.some_key_provider.some_name
          }

          state {
            method = method.some_method.some_method_name
            fallback {
              method = method.unencrypted.mig<caret>rate
            }
          }

          plan {
            method = method.some_method.some_method_name
          }
        }
      }""");
    PsiElement psiElement = HilItTestUtil.getElementAtCaret(fixture);
    assertTrue(psiElement instanceof HCLBlock);
    HCLBlock block = (HCLBlock)psiElement;
    ReadAction.run(() -> {
      assertNotNull(block.getObject());
      assertEquals("unencrypted", UtilKt.getNameElementUnquoted(block, 1));
      assertEquals("migrate", UtilKt.getNameElementUnquoted(block, 2));
    });
  }

  @Test
  public void testEncryptionPlanMethodReference(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("main.tofu", """
      terraform {
        encryption {
          key_provider "some_key_provider" "some_name" {
          }

          method "some_method" "some_method_name" {
            keys = key_provider.some_key_provider.some_name
          }

          state {
            method = method.some_method.some_method_name
          }

          plan {
            method = method.some_method.some_me<caret>thod_name
          }
        }
      }""");
    PsiElement psiElement = HilItTestUtil.getElementAtCaret(fixture);
    assertTrue(psiElement instanceof HCLBlock);
    HCLBlock block = (HCLBlock)psiElement;
    ReadAction.run(() -> {
      assertNotNull(block.getObject());
      assertEquals("some_method", UtilKt.getNameElementUnquoted(block, 1));
      assertEquals("some_method_name", UtilKt.getNameElementUnquoted(block, 2));
    });
  }

  @Test
  public void testEncryptionPlanFallbackMethodReference(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("main.tofu", """
      terraform {
        encryption {
          key_provider "some_key_provider" "some_name" {
          }

          method "unencrypted2" "migrate2" {}

          method "some_method" "some_method_name" {
            keys = key_provider.some_key_provider.some_name
          }

          state {
            method = method.some_method.some_method_name
          }

          plan {
            method = method.some_method.some_method_name
            fallback {
              method = method.unencrypted2.mig<caret>rate2
            }
          }
        }
      }""");
    PsiElement psiElement = HilItTestUtil.getElementAtCaret(fixture);
    assertTrue(psiElement instanceof HCLBlock);
    HCLBlock block = (HCLBlock)psiElement;
    ReadAction.run(() -> {
      assertNotNull(block.getObject());
      assertEquals("unencrypted2", UtilKt.getNameElementUnquoted(block, 1));
      assertEquals("migrate2", UtilKt.getNameElementUnquoted(block, 2));
    });
  }
}
