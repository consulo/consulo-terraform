// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

public class PropertyOrBlock {
  private final @Nullable Property property;
  private final @Nullable Block block;

  public PropertyOrBlock(@Nullable Property property, @Nullable Block block) {
    this.property = property;
    this.block = block;
    assert property != null || block != null;
  }

  public @Nullable Property getProperty() {
    return property;
  }

  public @Nullable Block getBlock() {
    return block;
  }
}
