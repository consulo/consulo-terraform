// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.intellij.terraform.config.Constants;
import org.jspecify.annotations.Nullable;

import java.util.List;

public class ResourceType extends BlockType implements ProviderDefinedType {
  private final String type;
  private final ProviderType provider;

  public ResourceType(String type, ProviderType provider, List<PropertyOrBlockType> properties) {
    this(type, provider, properties, null);
  }

  public ResourceType(String type, ProviderType provider, List<PropertyOrBlockType> properties, @Nullable BlockType blockType) {
    super(Constants.HCL_RESOURCE_IDENTIFIER, 2, blockType, HclTypeModelKt.withDefaults(properties, TfTypeModel.AbstractResource));
    this.type = type;
    this.provider = provider;
  }

  @Override
  public String getType() {
    return type;
  }

  @Override
  public ProviderType getProvider() {
    return provider;
  }

  @Override
  public String toString() {
    return "ResourceType (type='" + type + "', provider='" + provider.getPresentableText() + "')";
  }

  @Override
  public String getPresentableText() {
    return getLiteral() + " (" + type + ")";
  }
}
