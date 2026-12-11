// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu;

import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.inspection.TfUnknownBlockTypeInspection;
import org.intellij.terraform.it.hil.HilItTestUtil;
import org.intellij.terraform.opentofu.inspection.OpenTofuUnknownEncryptionMethodInspection;
import org.intellij.terraform.opentofu.inspection.OpenTofuUnknownKeyProviderInspection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(HeadlessProjectExtension.class)
public class OpenTofuInspectionTest {

  @Test
  public void testDetectUnknownKeyProvider(CodeInsightTestFixture fixture) throws Exception {
    HilItTestUtil.enableInspections(fixture, OpenTofuUnknownKeyProviderInspection.class);
    String errorMessage = HCLLocalize.opentofuUnknownKeyProviderInspectionMessage("unknown").get();
    fixture.configureByText("test.tofu", """
      terraform {
        encryption {
           key_provider "pbkdf2" "foo" {
            passphrase = "correct-horse-battery-staple"
            key_length = 32
            iterations = 600000
            salt_length = 32
            hash_function = "sha512"
          }
      
          method "aes_gcm" "yourname" {
            keys = key_provider.pbkdf2.<error descr="%1$s">unknown</error>
          }
          method "aes_gcm" "yourname2" {
            keys = key_provider.pbkdf2.foo
          }
        }
      }""".formatted(errorMessage));
    HilItTestUtil.checkHighlighting(fixture, true, false, true);
  }

  @Test
  public void testDetectUnknownMethod(CodeInsightTestFixture fixture) throws Exception {
    HilItTestUtil.enableInspections(fixture, OpenTofuUnknownEncryptionMethodInspection.class);
    String errorMessage = HCLLocalize.opentofuUnknownEncryptionMethodInspectionMessage("unknown").get();
    fixture.configureByText("test.tofu", """
      terraform {
        encryption {
           key_provider "pbkdf2" "foo" {
            passphrase = "correct-horse-battery-staple"
            key_length = 32
            iterations = 600000
            salt_length = 32
            hash_function = "sha512"
          }
      
          method "aes_gcm" "yourname" {
            keys = key_provider.pbkdf2.foo
          }

          state {
            method = method.aes_gcm.yourname
          }
          
          plan {
            method = method.aes_gcm.<error descr="%1$s">unknown</error>
          }
        }        
      }""".formatted(errorMessage));
    HilItTestUtil.checkHighlighting(fixture, true, false, true);
  }

  @Test
  public void testDetectTerraformOnlyRootBlock(CodeInsightTestFixture fixture) throws Exception {
    HilItTestUtil.enableInspections(fixture, TfUnknownBlockTypeInspection.class);
    String errorMessage = HCLLocalize.unknownBlockTypeInspectionUnknownBlockTypeErrorMessage("action").get();
    fixture.configureByText("test.tofu", """
      <warning descr="%1$s">action</warning> "local_command" "bash_example" {
      }""".formatted(errorMessage));
    HilItTestUtil.checkHighlighting(fixture, true, false, true);
  }
}
