// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.model;

import consulo.language.psi.PsiElement;

import java.util.Objects;

public final class TftplVariable {
  private final String name;
  private final TftplVariableType type;
  private final PsiElement navigationElement;

  public TftplVariable(String name, TftplVariableType type, PsiElement navigationElement) {
    this.name = name;
    this.type = type;
    this.navigationElement = navigationElement;
  }

  public String getName() {
    return name;
  }

  public TftplVariableType getType() {
    return type;
  }

  public PsiElement getNavigationElement() {
    return navigationElement;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof TftplVariable that)) return false;
    return name.equals(that.name) && type == that.type && navigationElement.equals(that.navigationElement);
  }

  @Override
  public int hashCode() {
    return Objects.hash(name, type, navigationElement);
  }

  @Override
  public String toString() {
    return "TftplVariable(name=" + name + ", type=" + type + ", navigationElement=" + navigationElement + ")";
  }
}
