// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu;

import consulo.language.file.LanguageFileType;
import consulo.localize.LocalizeValue;
import consulo.terraform.icon.TerraformIconGroup;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.image.Image;
import org.intellij.terraform.config.TerraformLanguage;

public final class OpenTofuFileType extends LanguageFileType {
  public static final OpenTofuFileType INSTANCE = new OpenTofuFileType();

  private static final String DEFAULT_EXTENSION = "tofu";

  private OpenTofuFileType() {
    super(TerraformLanguage.INSTANCE);
  }

  @Override
  public Image getIcon() {
    return TerraformIconGroup.opentofu();
  }

  @Override
  public String getDefaultExtension() {
    return DEFAULT_EXTENSION;
  }

  @Override
  public LocalizeValue getDescription() {
    return HCLLocalize.opentofuDisplayName();
  }

  @Override
  public String getId() {
    return "OpenTofu";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.opentofuDisplayName();
  }
}
