// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import consulo.language.Language;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.HILCompatibleLanguage;

public final class TerraformLanguage extends Language implements HILCompatibleLanguage {
  public static final TerraformLanguage INSTANCE = new TerraformLanguage();

  private TerraformLanguage() {
    super(HCLLanguage.INSTANCE, "HCL-Terraform");
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.terraformDisplayName();
  }
}
