// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

import consulo.language.file.LanguageFileType;
import consulo.localize.LocalizeValue;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.image.Image;

public final class HILFileType extends LanguageFileType {
  public static final HILFileType INSTANCE = new HILFileType();

  private static final String DEFAULT_EXTENSION = "hil";

  private HILFileType() {
    super(HILLanguage.INSTANCE);
  }

  @Override
  public Image getIcon() {
    return PlatformIconGroup.filetypesCustom();
  }

  @Override
  public String getDefaultExtension() {
    return DEFAULT_EXTENSION;
  }

  @Override
  public LocalizeValue getDescription() {
    return HCLLocalize.hilfiletypeDescription();
  }

  @Override
  public String getId() {
    return "HIL";
  }

  @Override
  public String toString() {
    return getId();
  }
}
