// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class NestingInfo {
  private final NestingType type;
  private final @Nullable Integer mix;
  private final @Nullable Integer max;

  public NestingInfo(NestingType type, @Nullable Integer mix, @Nullable Integer max) {
    this.type = type;
    this.mix = mix;
    this.max = max;
  }

  public NestingType getType() {
    return type;
  }

  public @Nullable Integer getMix() {
    return mix;
  }

  public @Nullable Integer getMax() {
    return max;
  }

  @Override
  public boolean equals(@Nullable Object o) {
    if (this == o) return true;
    if (!(o instanceof NestingInfo that)) return false;
    return type == that.type && Objects.equals(mix, that.mix) && Objects.equals(max, that.max);
  }

  @Override
  public int hashCode() {
    return Objects.hash(type, mix, max);
  }

  @Override
  public String toString() {
    return "NestingInfo(type=" + type + ", mix=" + mix + ", max=" + max + ")";
  }
}
