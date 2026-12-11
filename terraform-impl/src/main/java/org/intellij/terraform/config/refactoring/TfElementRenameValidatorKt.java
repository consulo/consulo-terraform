// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.refactoring;

public final class TfElementRenameValidatorKt {
  public static boolean isValidHclIdentifier(String name) {
    if (name.isEmpty()) return false;
    if (!isHclIdentifierStart(name.charAt(0))) return false;

    for (int i = 1; i < name.length(); i++) {
      if (!isHclIdentifierPart(name.charAt(i))) return false;
    }
    return true;
  }

  private static boolean isHclIdentifierStart(char c) {
    return c == '_' || Character.isUnicodeIdentifierStart(c);
  }

  private static boolean isHclIdentifierPart(char c) {
    return c == '-' || Character.isUnicodeIdentifierPart(c);
  }

  private TfElementRenameValidatorKt() {
  }
}
