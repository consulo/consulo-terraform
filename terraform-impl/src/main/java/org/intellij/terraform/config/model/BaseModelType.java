// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public class BaseModelType {
  private final @Nullable String description;
  private final @Nullable String descriptionKind;
  private final boolean optional;
  private final boolean required;
  private final boolean computed;
  private final @Nullable String deprecated;
  private final @Nullable List<String> conflictsWith;

  public BaseModelType() {
    this(null, null, false, false, false, null, null);
  }

  public BaseModelType(@Nullable String description,
                       @Nullable String descriptionKind,
                       boolean optional,
                       boolean required,
                       boolean computed,
                       @Nullable String deprecated,
                       @Nullable List<String> conflictsWith) {
    this.description = description;
    this.descriptionKind = descriptionKind;
    this.optional = optional;
    this.required = required;
    this.computed = computed;
    this.deprecated = deprecated;
    this.conflictsWith = conflictsWith;
  }

  public @Nullable String getDescription() {
    return description;
  }

  public @Nullable String getDescriptionKind() {
    return descriptionKind;
  }

  public boolean getOptional() {
    return optional;
  }

  public boolean getRequired() {
    return required;
  }

  public boolean getComputed() {
    return computed;
  }

  public @Nullable String getDeprecated() {
    return deprecated;
  }

  public @Nullable List<String> getConflictsWith() {
    return conflictsWith;
  }

  @Override
  public boolean equals(@Nullable Object other) {
    if (this == other) return true;
    if (!(other instanceof BaseModelType that)) return false;

    if (!Objects.equals(description, that.description)) return false;
    if (optional != that.optional) return false;
    if (required != that.required) return false;
    if (computed != that.computed) return false;
    if (!Objects.equals(deprecated, that.deprecated)) return false;
    if (!Objects.equals(conflictsWith, that.conflictsWith)) return false;

    return true;
  }

  @Override
  public int hashCode() {
    int result = description != null ? description.hashCode() : 0;
    result = 31 * result + Boolean.hashCode(required);
    result = 31 * result + (deprecated != null ? deprecated.hashCode() : 0);
    result = 31 * result + Boolean.hashCode(computed);
    result = 31 * result + (conflictsWith != null ? conflictsWith.hashCode() : 0);
    return result;
  }
}
