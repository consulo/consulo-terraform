// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template;

import consulo.language.file.LanguageFileType;
import consulo.localize.LocalizeValue;
import consulo.terraform.icon.TerraformIconGroup;
import consulo.terraform.localize.TftplLocalize;
import consulo.ui.image.Image;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.fileType.FileTypeIdentifiableByVirtualFile;
import org.intellij.terraform.hil.psi.template.TftplLanguage;

public final class TftplFileType extends LanguageFileType implements FileTypeIdentifiableByVirtualFile {
  public static final TftplFileType INSTANCE = new TftplFileType();

  private TftplFileType() {
    super(TftplLanguage.INSTANCE);
  }

  @Override
  public String getId() {
    return "Terraform Template";
  }

  @Override
  public LocalizeValue getDescription() {
    return TftplLocalize.terraformTemplateDisplayName();
  }

  @Override
  public String getDefaultExtension() {
    return "tftpl";
  }

  @Override
  public Image getIcon() {
    return TerraformIconGroup.terraform();
  }

  /**
   * Files explicitly associated with the template file type by the user (see {@link TftplFileTypeOverrides}).
   */
  @Override
  public boolean isMyFileType(VirtualFile file) {
    return TftplFileTypeOverrides.getInstance().isOverridden(file);
  }
}
