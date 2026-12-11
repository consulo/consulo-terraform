// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

public enum NestingType {
  NestingSingle,
  NestingGroup,
  NestingList,
  NestingSet,
  NestingMap,
  ;

  public static @Nullable NestingType fromString(String s) {
    return switch (s) {
      case "single" -> NestingSingle;
      case "group" -> NestingGroup;
      case "list" -> NestingList;
      case "set" -> NestingSet;
      case "map" -> NestingMap;
      default -> null;
    };
  }
}
