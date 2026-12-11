// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

public class OptionalType extends ContainerType<@Nullable HclType> {
  public OptionalType(@Nullable HclType nested) {
    super("optional", nested);
  }
}
