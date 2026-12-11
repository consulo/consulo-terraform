// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.language.psi.PsiElement;
import org.intellij.terraform.config.model.HclType;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * Wrapper for the FakeHCLProperty for type declaration, it is a workaround until the resolve to type declaration directly will be implemented
 */
public class FakeTypeProperty extends FakeHCLProperty {
  private final @Nullable HclType type;

  public FakeTypeProperty(String name, PsiElement parent, @Nullable HclType type) {
    this(name, parent, type, false);
  }

  public FakeTypeProperty(String name, PsiElement parent, @Nullable HclType type, boolean dynamic) {
    super(name, parent, dynamic);
    this.type = type;
  }

  public @Nullable HclType getType() {
    return type;
  }

  @Override
  public boolean isEquivalentTo(@Nullable PsiElement another) {
    if (!(another instanceof FakeTypeProperty other)) return super.isEquivalentTo(another);

    return Objects.equals(getName(), other.getName()) && Objects.equals(type, other.getType()) &&
           other.getManager().areElementsEquivalent(this.getParent(), other.getParent());
  }
}
