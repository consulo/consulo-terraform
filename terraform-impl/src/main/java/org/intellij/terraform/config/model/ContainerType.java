// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

import java.util.Objects;

// HCL2 expression types, from github.com/hashicorp/hcl2/typeexpr and github.com/zclconf/go-cty/cty
// null as inner type means error in type definition
public abstract class ContainerType<T extends @Nullable Object> extends HclTypeImpl {
  private final T elements;

  protected ContainerType(String name, T elements) {
    super(name);
    this.elements = elements;
  }

  public T getElements() {
    return elements;
  }

  @Override
  public String getPresentableText() {
    T elements = getElements();
    if (elements == null) {
      return baseName;
    }
    if (elements instanceof HclType) {
      return baseName + "(" + ((HclType)elements).getPresentableText() + ")";
    }
    return baseName + "(" + elements + ")";
  }

  @Override
  public boolean equals(@Nullable Object other) {
    if (this == other) return true;
    if (!(other instanceof ContainerType<?>)) return false;
    if (!super.equals(other)) return false;

    return Objects.equals(elements, ((ContainerType<?>)other).elements);
  }

  @Override
  public int hashCode() {
    int result = super.hashCode();
    result = 31 * result + (elements != null ? elements.hashCode() : 0);
    return result;
  }
}
