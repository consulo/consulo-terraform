// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

class ObjectTypeImpl extends ContainerType<@Nullable Map<String, @Nullable HclType>> implements ObjectType {
  private final @Nullable Set<String> optional;

  ObjectTypeImpl(@Nullable Map<String, @Nullable HclType> elements, @Nullable Set<String> optional) {
    super("object", elements);
    this.optional = optional;
  }

  public @Nullable Set<String> getOptional() {
    return optional;
  }

  @Override
  public String getPresentableText() {
    Map<String, @Nullable HclType> elements = getElements();
    if (elements == null || elements.isEmpty()) {
      return baseName;
    }
    return baseName + "({" + elements.entrySet().stream().map(it -> it.getKey() + "=" + it.getValue()).collect(Collectors.joining(", ")) + "})";
  }
}
