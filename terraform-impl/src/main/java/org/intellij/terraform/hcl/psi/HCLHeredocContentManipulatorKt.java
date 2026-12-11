// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi;

import consulo.language.ast.ASTNode;
import org.intellij.terraform.hcl.HCLElementTypes;

public final class HCLHeredocContentManipulatorKt {
  private HCLHeredocContentManipulatorKt() {
  }

  public static boolean isHD_EOL(ASTNode receiver) {
    return receiver.getElementType() == HCLElementTypes.HD_EOL;
  }
}
