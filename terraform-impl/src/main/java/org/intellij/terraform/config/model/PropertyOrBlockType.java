// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import consulo.virtualFileSystem.fileType.FileType;
import org.jspecify.annotations.Nullable;

import java.util.List;

public interface PropertyOrBlockType {
  PropertyOrBlockType[] EMPTY_ARRAY = new PropertyOrBlockType[0];

  String getName();

  // If one of optional or required is set, then this item can come from the configuration.
  // Both cannot be set.
  // If Optional is set, the value is optional.
  // If Required is set, the value is required.
  //
  // One of these must be set if the value is not computed.
  // That is: value either comes from the config, is computed, or is both.
  boolean getOptional();

  boolean getRequired();

  boolean getComputed();

  @Nullable String getDeprecated();

  @Nullable List<String> getConflictsWith();

  default boolean getConfigurable() {
    return getOptional() || getRequired();
  }

  default boolean canBeUsedIn(FileType fileType) {
    return true;
  }
}
