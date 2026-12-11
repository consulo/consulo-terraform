// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

// List is a sequence of values identified by consecutive whole numbers starting with zero.
// E.g. `list(number)` will match `[10, 20, 42]`
public class ListType extends ContainerType<@Nullable HclType> {
  public ListType(@Nullable HclType elements) {
    super("list", elements);
  }
}
