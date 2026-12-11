// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

public class Argument {
  private final HclType type;
  private final @Nullable String name;

  public Argument(HclType type) {
    this(type, null);
  }

  public Argument(HclType type, @Nullable String name) {
    this.type = type;
    this.name = name;
  }

  public HclType getType() {
    return type;
  }

  public @Nullable String getName() {
    return name;
  }
}
