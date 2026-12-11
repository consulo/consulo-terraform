// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.formatter;

import consulo.terraform.localize.HCLLocalize;

public enum LineCommenterPrefix {
  DOUBLE_SLASHES("//"),
  POUND_SIGN("#");

  private final String prefix;

  LineCommenterPrefix(String prefix) {
    this.prefix = prefix;
  }

  public String getPrefix() {
    return prefix;
  }

  @Override
  public String toString() {
    return switch (this) {
      case DOUBLE_SLASHES -> HCLLocalize.codeStyleLineCommenterDoubleSlashes().get();
      case POUND_SIGN -> HCLLocalize.codeStyleLineCommenterPoundSign().get();
    };
  }
}
