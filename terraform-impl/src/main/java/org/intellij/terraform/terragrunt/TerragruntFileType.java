// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.terragrunt;

import consulo.language.file.LanguageFileType;
import consulo.localize.LocalizeValue;
import consulo.terraform.icon.TerraformIconGroup;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.image.Image;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.HclFileTypeKt;

public final class TerragruntFileType extends LanguageFileType {
  public static final TerragruntFileType INSTANCE = new TerragruntFileType();

  private TerragruntFileType() {
    super(HCLLanguage.INSTANCE);
  }

  @Override
  public String getId() {
    return "Terragrunt";
  }

  @Override
  public LocalizeValue getDescription() {
    return HCLLocalize.terragruntDisplayName();
  }

  @Override
  public String getDefaultExtension() {
    return HclFileTypeKt.HCL_DEFAULT_EXTENSION;
  }

  @Override
  public Image getIcon() {
    return TerraformIconGroup.terragrunt();
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.terragruntDisplayName();
  }
}
