// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.stack.deployment;

import consulo.language.file.LanguageFileType;
import consulo.localize.LocalizeValue;
import consulo.terraform.icon.TerraformIconGroup;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.image.Image;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.HclFileTypeKt;

public final class TfDeployFileType extends LanguageFileType {
  public static final TfDeployFileType INSTANCE = new TfDeployFileType();

  private TfDeployFileType() {
    super(HCLLanguage.INSTANCE);
  }

  @Override
  public String getId() {
    return "Terraform Deployment";
  }

  @Override
  public LocalizeValue getDescription() {
    return HCLLocalize.terraformDeployName();
  }

  @Override
  public String getDefaultExtension() {
    return HclFileTypeKt.HCL_DEFAULT_EXTENSION;
  }

  @Override
  public Image getIcon() {
    return TerraformIconGroup.terraform();
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.terraformDeployName();
  }
}
