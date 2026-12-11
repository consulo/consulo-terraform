// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public class PropertyType extends BaseModelType implements PropertyOrBlockType {
  private final String name;
  private final HclType type;
  private final @Nullable Hint hint;
  private final boolean injectionAllowed;
  private final boolean sensitive;
  private final boolean hasDefault;

  public PropertyType(String name, HclType type) {
    this(name, type, null);
  }

  public PropertyType(String name, HclType type, @Nullable Hint hint) {
    this(name, type, hint, true);
  }

  public PropertyType(String name, HclType type, @Nullable Hint hint, boolean injectionAllowed) {
    this(name, type, hint, injectionAllowed, null, null, true, false, false, false, null, null, false);
  }

  /**
   * Full constructor. Defaults: hint = null, injectionAllowed = true, description = null, descriptionKind = null,
   * optional = true, required = false, computed = false, sensitive = false, deprecated = null, conflictsWith = null,
   * hasDefault = false.
   */
  public PropertyType(String name,
                      HclType type,
                      @Nullable Hint hint,
                      boolean injectionAllowed,
                      @Nullable String description,
                      @Nullable String descriptionKind,
                      boolean optional,
                      boolean required,
                      boolean computed,
                      boolean sensitive,
                      @Nullable String deprecated,
                      @Nullable List<String> conflictsWith,
                      boolean hasDefault) {
    super(description, descriptionKind, optional && !required, required, computed, deprecated, conflictsWith);
    this.name = name;
    this.type = type;
    this.hint = hint;
    this.injectionAllowed = injectionAllowed;
    this.sensitive = sensitive;
    this.hasDefault = hasDefault;
  }

  @Override
  public String getName() {
    return name;
  }

  public HclType getType() {
    return type;
  }

  public @Nullable Hint getHint() {
    return hint;
  }

  public boolean getInjectionAllowed() {
    return injectionAllowed;
  }

  public boolean getSensitive() {
    return sensitive;
  }

  public boolean getHasDefault() {
    return hasDefault;
  }

  @Override
  public String toString() {
    return "PropertyType (name='" + name + "', type='" + type.getPresentableText() + "')";
  }

  @Override
  public boolean equals(@Nullable Object other) {
    if (this == other) return true;
    if (other == null || getClass() != other.getClass()) return false;
    if (!super.equals(other)) return false;

    PropertyType that = (PropertyType)other;

    if (!name.equals(that.name)) return false;
    if (!type.equals(that.type)) return false;
    if (!Objects.equals(hint, that.hint)) return false;
    if (injectionAllowed != that.injectionAllowed) return false;
    if (hasDefault != that.hasDefault) return false;

    return true;
  }

  @Override
  public int hashCode() {
    int result = super.hashCode();
    result = 31 * result + name.hashCode();
    result = 31 * result + type.hashCode();
    result = 31 * result + (hint != null ? hint.hashCode() : 0);
    result = 31 * result + Boolean.hashCode(injectionAllowed);
    result = 31 * result + Boolean.hashCode(hasDefault);
    return result;
  }
}
