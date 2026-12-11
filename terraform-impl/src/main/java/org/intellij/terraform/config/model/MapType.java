// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

// Map is a collection of values where each is identified by a string label.
// E.g. `map(number)` will match `{a=10, b=20}`
public class MapType extends ContainerType<@Nullable HclType> {
  public MapType(@Nullable HclType elements) {
    super("map", elements);
  }
}
