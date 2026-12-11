// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.formatter;

import consulo.terraform.localize.HCLLocalize;

public enum PropertyAlignment {
  DO_NOT_ALIGN,
  ON_VALUE,
  ON_EQUALS;

  @Override
  public String toString() {
    return switch (this) {
      case DO_NOT_ALIGN -> HCLLocalize.codeStyleAlignPropertiesDoNotAlign().get();
      case ON_VALUE -> HCLLocalize.codeStyleAlignPropertiesOnValue().get();
      case ON_EQUALS -> HCLLocalize.codeStyleAlignPropertiesOnEquals().get();
    };
  }
}
