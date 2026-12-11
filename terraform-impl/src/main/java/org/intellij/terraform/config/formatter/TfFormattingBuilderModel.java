// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.formatter;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import org.intellij.terraform.config.TerraformLanguage;
import org.intellij.terraform.hcl.formatter.HCLFormattingBuilderModel;

@ExtensionImpl
public class TfFormattingBuilderModel extends HCLFormattingBuilderModel {
  public TfFormattingBuilderModel() {
    super(TerraformLanguage.INSTANCE);
  }

  @Override
  public Language getLanguage() {
    return TerraformLanguage.INSTANCE;
  }
}
