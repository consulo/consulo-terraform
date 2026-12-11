// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl;

import consulo.language.file.LanguageFileType;
import consulo.localize.LocalizeValue;
import consulo.terraform.icon.TerraformIconGroup;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.image.Image;

public final class HclFileType extends LanguageFileType {
  public static final HclFileType INSTANCE = new HclFileType();

  private HclFileType() {
    super(HCLLanguage.INSTANCE);
  }

  @Override
  public Image getIcon() {
    return TerraformIconGroup.hashicorp();
  }

  @Override
  public String getDefaultExtension() {
    return HclFileTypeKt.HCL_DEFAULT_EXTENSION;
  }

  @Override
  public LocalizeValue getDescription() {
    return HCLLocalize.hclfiletypeDescription();
  }

  @Override
  public String getId() {
    return "HCL";
  }
}
