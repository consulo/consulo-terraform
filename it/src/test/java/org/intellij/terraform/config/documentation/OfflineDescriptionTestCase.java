// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.documentation;

import consulo.application.ReadAction;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.psi.PsiElement;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.it.TfItTestUtil;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The descriptions are those of the bundled provider schemas (azapi, auth0), which are not bundled.
 */
@ExtendWith(HeadlessProjectExtension.class)
@Disabled("depends on the bundled provider schemas (azapi, auth0), not bundled")
public class OfflineDescriptionTestCase {
  @Test
  public void testOfflineProviderDescriptionExists(CodeInsightTestFixture fixture) throws Exception {
    TfTypeModel model = TypeModelProvider.getGlobalModel();
    fixture.configureByText("main.tf", """
      terraform {
        required_providers {
          azapi = {
            source  = "Azure/azapi"
            version = "1.13.1"
          }
        }
      }
      provider "az<caret>api" {}
      """);
    PsiElement element = TfItTestUtil.getElementAtCaret(fixture);
    ReadAction.run(() -> {
      var providerType = model.getProviderType("azapi", element);
      assertNotNull(providerType == null ? null : providerType.getDescription());
    });
  }

  @Test
  public void testOfflineResourceDescriptionExists(CodeInsightTestFixture fixture) throws Exception {
    TfTypeModel model = TypeModelProvider.getGlobalModel();
    fixture.configureByText("main.tf", """
      terraform {
        required_providers {
          auth0 = {
            source  = "auth0/auth0"
            version = "1.3.0"
          }
        }
      }

      resource "auth0<caret>_action" "action" {
        code = ""
        name = ""
      }
      """);
    PsiElement element = TfItTestUtil.getElementAtCaret(fixture);
    ReadAction.run(() -> {
      var providerType = model.getResourceType("auth0_action", element);
      assertNotNull(providerType == null ? null : providerType.getDescription());
    });
  }

  @Test
  public void testOfflineDatasourceDescriptionExists(CodeInsightTestFixture fixture) throws Exception {
    TfTypeModel model = TypeModelProvider.getGlobalModel();
    fixture.configureByText("main.tf", """
      terraform {
        required_providers {
          auth0 = {
            source  = "auth0/auth0"
            version = "1.3.0"
          }
        }
      }
      data "auth0_a<caret>ttack_protection" "protection" {

      }
      """);
    PsiElement element = TfItTestUtil.getElementAtCaret(fixture);
    ReadAction.run(() -> {
      var providerType = model.getDataSourceType("auth0_attack_protection", element);
      assertNotNull(providerType == null ? null : providerType.getDescription());
    });
  }
}
