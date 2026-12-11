// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HCLPsiImplUtilsKt {
  private HCLPsiImplUtilsKt() {
  }

  public static int getIndentation(CharSequence receiver) {
    int x = 0;
    for (int i = 0; i < receiver.length(); i++) {
      if (Character.isWhitespace(receiver.charAt(i))) x++;
      else return x;
    }
    return x;
  }
}
