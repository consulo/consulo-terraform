// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

// Actual model
public class Property {
  private final PropertyType type;
  private final @Nullable Object value;

  public Property(PropertyType type, @Nullable Object value) {
    this.type = type;
    this.value = value;
  }

  public PropertyType getType() {
    return type;
  }

  public @Nullable Object getValue() {
    return value;
  }

  public PropertyOrBlock toPOB() {
    return new PropertyOrBlock(this, null);
  }
}
