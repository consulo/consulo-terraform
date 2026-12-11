// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.stream.Collectors;

// Tuple is a sequence of elements identified by consecutive whole numbers starting with zero,
// where each element has its own type.
// E.g. `tuple([string, number, bool])` would match a value like `["a", 15, true]`
public class TupleType extends ContainerType<List<@Nullable HclType>> {
  public TupleType(List<@Nullable HclType> elements) {
    super("tuple", elements);
  }

  @Override
  public String getPresentableText() {
    return baseName + "([" + getElements().stream().map(String::valueOf).collect(Collectors.joining(", ")) + "])";
  }
}
