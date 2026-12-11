// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

public class Block {
  private final BlockType type;
  private final PropertyOrBlock[] properties;

  public Block(BlockType type, PropertyOrBlock... properties) {
    this.type = type;
    this.properties = properties;
  }

  /**
   * Named {@code getBlockType()} (not {@code getType()}) so that {@link Variable#getType()} can return the variable value type.
   */
  public BlockType getBlockType() {
    return type;
  }

  public PropertyOrBlock[] getProperties() {
    return properties;
  }

  public PropertyOrBlock toPOB() {
    return new PropertyOrBlock(null, this);
  }
}
