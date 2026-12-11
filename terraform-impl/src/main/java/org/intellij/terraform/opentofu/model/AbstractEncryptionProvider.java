// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu.model;

import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.NamedType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.TfTypeModelKt;
import org.intellij.terraform.opentofu.OpenTofuConstants;
import org.jspecify.annotations.Nullable;

import java.util.List;

//<editor-fold desc="Encryption providers">
public class AbstractEncryptionProvider extends BlockType implements NamedType {
  private final String type;

  public AbstractEncryptionProvider(String type, List<PropertyOrBlockType> properties) {
    this(type, properties, null);
  }

  public AbstractEncryptionProvider(String type, List<PropertyOrBlockType> properties, @Nullable BlockType blockType) {
    super(OpenTofuConstants.TOFU_KEY_PROVIDER,
          2,
          blockType != null ? blockType.getDescription() : null,
          blockType != null ? blockType.getDescriptionKind() : null,
          blockType != null && blockType.getOptional(),
          blockType != null && blockType.getRequired(),
          blockType != null && blockType.getComputed(),
          blockType != null ? blockType.getDeprecated() : null,
          blockType != null ? blockType.getConflictsWith() : null,
          blockType != null ? blockType.getNesting() : null,
          TfTypeModelKt.toMap(properties));
    this.type = type;
  }

  @Override
  public String getType() {
    return type;
  }

  @Override
  public String toString() {
    return "Encryption Provider (type='" + type + "')";
  }

  @Override
  public String getPresentableText() {
    return getLiteral() + " (" + type + ")";
  }
}
