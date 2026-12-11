// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

public class VariadicArgument extends Argument {
  public VariadicArgument(HclType type) {
    super(type);
  }

  public VariadicArgument(HclType type, @Nullable String name) {
    super(type, name);
  }
}
