// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.intellij.terraform.config.Constants;
import org.jspecify.annotations.Nullable;

import java.util.Map;

public class ActionType extends BlockType implements ProviderDefinedType {
  private final String type;
  private final ProviderType provider;
  private final Map<String, PropertyOrBlockType> configs;

  public ActionType(String type, ProviderType provider) {
    this(type, provider, null);
  }

  public ActionType(String type, ProviderType provider, @Nullable BlockType blockType) {
    super(Constants.HCL_ACTION_IDENTIFIER, 2, blockType, TfTypeModel.Action.getProperties());
    this.type = type;
    this.provider = provider;
    this.configs = blockType != null ? blockType.getProperties() : Map.of();
  }

  @Override
  public String getType() {
    return type;
  }

  @Override
  public ProviderType getProvider() {
    return provider;
  }

  public Map<String, PropertyOrBlockType> getConfigs() {
    return configs;
  }
}
