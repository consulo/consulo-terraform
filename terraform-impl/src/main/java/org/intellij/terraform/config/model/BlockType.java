// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class BlockType extends BaseModelType implements PropertyOrBlockType, ObjectType {
  private final String literal;
  private final int args;
  private final @Nullable NestingInfo nesting;
  private final Map<String, PropertyOrBlockType> properties;

  public BlockType(String literal) {
    this(literal, 0);
  }

  public BlockType(String literal, int args) {
    this(literal, args, Map.of());
  }

  public BlockType(String literal, int args, Map<String, PropertyOrBlockType> properties) {
    this(literal, args, null, null, true, false, false, null, null, null, properties);
  }

  /**
   * Full constructor. Defaults: args = 0, description = null, descriptionKind = null, optional = true, required = false,
   * computed = false, deprecated = null, conflictsWith = null, nesting = null, properties = empty map.
   */
  public BlockType(String literal,
                   int args,
                   @Nullable String description,
                   @Nullable String descriptionKind,
                   boolean optional,
                   boolean required,
                   boolean computed,
                   @Nullable String deprecated,
                   @Nullable List<String> conflictsWith,
                   @Nullable NestingInfo nesting,
                   Map<String, PropertyOrBlockType> properties) {
    super(description, descriptionKind, optional && !required, required, computed, deprecated, conflictsWith);
    this.literal = literal;
    this.args = args;
    this.nesting = nesting;
    this.properties = properties;
  }

  public BlockType(String literal, int args, @Nullable BlockType inherited, Map<String, PropertyOrBlockType> properties) {
    this(literal,
         args,
         inherited != null ? inherited.getDescription() : null,
         inherited != null ? inherited.getDescriptionKind() : null,
         inherited != null && inherited.getOptional(),
         inherited != null && inherited.getRequired(),
         inherited != null && inherited.getComputed(),
         inherited != null ? inherited.getDeprecated() : null,
         inherited != null ? inherited.getConflictsWith() : null,
         inherited != null ? inherited.getNesting() : null,
         properties);
  }

  public String getLiteral() {
    return literal;
  }

  public int getArgs() {
    return args;
  }

  public @Nullable NestingInfo getNesting() {
    return nesting;
  }

  public Map<String, PropertyOrBlockType> getProperties() {
    return properties;
  }

  @Override
  public String getName() {
    return literal;
  }

  @Override
  public Map<String, @Nullable HclType> getElements() {
    Map<String, @Nullable HclType> result = new LinkedHashMap<>();
    for (Map.Entry<String, PropertyOrBlockType> entry : getProperties().entrySet()) {
      PropertyOrBlockType value = entry.getValue();
      if (value instanceof PropertyType propertyType) {
        result.put(entry.getKey(), propertyType.getType());
      }
      else if (value instanceof BlockType blockType) {
        result.put(entry.getKey(), blockType);
      }
      else {
        throw new IllegalStateException("Unexpected value type: " + value.getClass().getCanonicalName());
      }
    }
    return result;
  }

  @Override
  public String getPresentableText() {
    Map<String, @Nullable HclType> elements = getElements();
    if (elements.isEmpty()) {
      return literal;
    }
    return literal + "({" + elements.entrySet().stream().map(it -> it.getKey() + "=" + it.getValue()).collect(Collectors.joining(", ")) + "})";
  }

  @Override
  public boolean equals(@Nullable Object other) {
    if (this == other) return true;
    if (other == null || getClass() != other.getClass()) return false;
    if (!super.equals(other)) return false;

    BlockType that = (BlockType)other;

    if (!literal.equals(that.literal)) return false;
    if (args != that.args) return false;
    if (!properties.equals(that.properties)) return false;

    return true;
  }

  @Override
  public int hashCode() {
    int result = super.hashCode();
    result = 31 * result + literal.hashCode();
    result = 31 * result + args;
    result = 31 * result + properties.hashCode();
    return result;
  }

  @Override
  public String toString() {
    return "BlockType (" + this.getPresentableText() + ")";
  }
}
