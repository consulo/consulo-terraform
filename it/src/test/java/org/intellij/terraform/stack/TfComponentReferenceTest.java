// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.stack;

import consulo.application.ReadAction;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.psi.PsiReference;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.intellij.terraform.stack.component.TfComponentFileTypeKt.TF_COMPONENT_EXTENSION;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The light fixture adds files to its source root: here they go to {@link CodeInsightTestFixture#SOURCE_ROOT}, next to
 * the configured file.
 */
@ExtendWith(HeadlessProjectExtension.class)
public class TfComponentReferenceTest {
  private static final String fileName = "test." + TF_COMPONENT_EXTENSION;

  @Test
  public void testInputsReference(CodeInsightTestFixture fixture) throws Exception {
    fixture.addFileToProject(CodeInsightTestFixture.SOURCE_ROOT + "/eks-addon/variables.tf", """
      variable "cluster_certificate_authority_data" {
        type    = string
      }
      variable "oidc_binding_id" {
        type        = string
        description = "used for component dependency"
      }""");

    fixture.configureByText(fileName, """
      component "k8s-addons" {
        source = "./eks-addon"

        inputs = {
          cluster_certificate_authority_data = "some_certificate"
          <caret>oidc_binding_id             = "test_id"
        }
        providers = { }
      }""");

    PsiReference reference = fixture.getReferenceAtCaretPosition();
    ReadAction.run(() -> {
      if (!((reference != null ? reference.resolve() : null) instanceof HCLBlock variable)) {
        throw new AssertionError("Expected variable block");
      }
      assertEquals("oidc_binding_id", variable.getName());
      assertTrue(TfPsiPatterns.VariableRootBlock.accepts(variable));
    });
  }

  @Test
  public void testProvidersReference(CodeInsightTestFixture fixture) throws Exception {
    fixture.addFileToProject(CodeInsightTestFixture.SOURCE_ROOT + "/k8s-namespace/versions.tf", """
      terraform {
        required_version = ">= 1.3"
        required_providers {
          helm = {
            source  = "hashicorp/helm"
            version = ">= 2.7"
          }
          kubectl = {
            source  = "alekc/kubectl"
            version = ">= 2.0"
          }
        }
      }""");

    fixture.configureByText(fileName, """
      component "k8s-namespace" {
        source = "./k8s-namespace"
        providers = {
          <caret>helm = provider.helm.helm_v3
          kubectl = provider.kubectl.this
        }
        inputs = { }
      }""");
    PsiReference reference = fixture.getReferenceAtCaretPosition();
    ReadAction.run(() -> {
      if (!((reference != null ? reference.resolve() : null) instanceof HCLProperty requiredProvider)) {
        throw new AssertionError("Expected required provider property");
      }
      assertEquals("helm", requiredProvider.getName());
      assertTrue(TfPsiPatterns.RequiredProvidersProperty.accepts(requiredProvider));
    });
  }
}
