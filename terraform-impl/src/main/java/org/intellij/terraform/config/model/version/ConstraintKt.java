// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.version;

import java.util.Arrays;

public final class ConstraintKt {
  private ConstraintKt() {
  }

  @SuppressWarnings({"ConstantConditions", "StatementWithEmptyBody"})
  public static boolean prereleaseCheck(Version v, Version c) {
    boolean vPre = !v.getPre().isEmpty();
    boolean cPre = !c.getPre().isEmpty();
    if (cPre && vPre) {
      // A constraint with a pre-release can only match a pre-release version
      // with the same base segments.
      return Arrays.equals(c.getSegments(), v.getSegments());
    }
    if (!cPre && vPre) {
      // A constraint without a pre-release can only match a version without a
      // pre-release.
      return false;
    }
    if (cPre && !vPre) {
      // OK, except with the pessimistic operator
    }
    if (!cPre && !vPre) {
      // OK
    }
    return true;
  }
}
