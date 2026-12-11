// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

public class HclTypeImpl implements HclType {
  protected final String baseName;

  public HclTypeImpl(String baseName) {
    this.baseName = baseName;
  }

  @Override
  public String getPresentableText() {
    return baseName;
  }

  @Override
  public String toString() {
    return getPresentableText();
  }

  @Override
  public boolean equals(@Nullable Object other) {
    if (this == other) return true;
    if (!(other instanceof HclTypeImpl)) return false;

    return getPresentableText().equals(((HclTypeImpl)other).getPresentableText());
  }

  @Override
  public int hashCode() {
    return getPresentableText().hashCode();
  }
}
