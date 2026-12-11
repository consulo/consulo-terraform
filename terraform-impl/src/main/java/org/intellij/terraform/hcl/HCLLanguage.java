// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl;

import consulo.language.Language;

public final class HCLLanguage extends Language implements HILCompatibleLanguage {
  public static final HCLLanguage INSTANCE = new HCLLanguage();

  private HCLLanguage() {
    super("HCL");
  }

  @Override
  public boolean isCaseSensitive() {
    return true;
  }
}
