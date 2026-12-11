// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import java.util.List;

public class PrimitiveType extends HclTypeImpl {
  private final List<String> suggestedValues;

  public PrimitiveType(String name) {
    this(name, List.of());
  }

  public PrimitiveType(String name, List<String> suggestedValues) {
    super(name);
    this.suggestedValues = suggestedValues;
  }

  @Override
  public List<String> getSuggestedValues() {
    return suggestedValues;
  }
}
