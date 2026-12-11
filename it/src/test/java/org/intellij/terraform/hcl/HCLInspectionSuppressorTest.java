// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl;

import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import org.intellij.terraform.hil.inspection.HILUnresolvedReferenceInspection;
import org.intellij.terraform.it.TfItTestUtil;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(HeadlessProjectExtension.class)
public class HCLInspectionSuppressorTest {
  private static final String NO_SUPPRESS_ACTION =
    "the suppress actions need FileModificationService and the intention actions of an editor, not available headless";

  private static void setUp(CodeInsightTestFixture fixture) {
    TfItTestUtil.enableInspections(fixture, HILUnresolvedReferenceInspection.class);
  }

  @Test
  public void testInspectionSuppressedProperty(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      provider "aws" {
        region = "us-east-1"
      }

      resource "aws_instance" "example" {
        ami           = "ami-12345678"
        # noinspection HILUnresolvedReference
        instance_type = var.unresolved_property\s
      }
      """);
  }

  @Test
  public void testInspectionSuppressedBlock(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    TfItTestUtil.configureAndCheck(fixture, "main.tf", """
       # noinspection HILUnresolvedReference
      data "aws_servicequotas_service_quota" "managed_by_name" {
        for_each = local.quotas_to_manage_by_name

        service_code = each.value.service_code
        quota_name   = each.value.quota_name
      }
      """);
  }

  @Test
  @Disabled(NO_SUPPRESS_ACTION)
  public void testSuppressUnresolvedProperty() {
  }

  @Test
  @Disabled(NO_SUPPRESS_ACTION)
  public void testSuppressUnresolvedBlock() {
  }
}
