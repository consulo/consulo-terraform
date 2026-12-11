// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

// Set is a collection of unique values that do not have any secondary identifiers or ordering.
public class SetType extends ContainerType<@Nullable HclType> {
  public SetType(@Nullable HclType elements) {
    super("set", elements);
  }
}
