// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi.template;

import consulo.language.Language;
import consulo.language.template.TemplateLanguage;

public final class TftplLanguage extends Language implements TemplateLanguage {
  public static final TftplLanguage INSTANCE = new TftplLanguage();

  private TftplLanguage() {
    super("TFTPL");
  }
}
