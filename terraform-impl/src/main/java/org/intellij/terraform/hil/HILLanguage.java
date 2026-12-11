// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

import consulo.language.Language;
import consulo.language.file.LanguageFileType;
import consulo.localize.LocalizeValue;

public final class HILLanguage extends Language {
  public static final HILLanguage INSTANCE = new HILLanguage();

  private HILLanguage() {
    super("HIL");
  }

  @Override
  public boolean isCaseSensitive() {
    return true;
  }

  @Override
  public LanguageFileType getAssociatedFileType() {
    return HILFileType.INSTANCE;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return LocalizeValue.of("HashiCorp Interpolation Language");
  }
}
