// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import consulo.language.file.LanguageFileType;
import consulo.localize.LocalizeValue;
import consulo.terraform.icon.TerraformIconGroup;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.image.Image;

public final class TerraformFileType extends LanguageFileType {
  public static final TerraformFileType INSTANCE = new TerraformFileType();

  private TerraformFileType() {
    super(TerraformLanguage.INSTANCE);
  }

  @Override
  public Image getIcon() {
    return TerraformIconGroup.terraform();
  }

  @Override
  public String getDefaultExtension() {
    return TerraformFileTypeKt.DEFAULT_EXTENSION;
  }

  @Override
  public LocalizeValue getDescription() {
    return HCLLocalize.terraformfiletypeDescription();
  }

  @Override
  public String getId() {
    return "Terraform";
  }
}
