// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.intellij.terraform.config.Constants;
import org.jspecify.annotations.Nullable;

public class EphemeralType extends BlockType implements ProviderDefinedType {
  private final String type;
  private final ProviderType provider;

  public EphemeralType(String type, ProviderType provider) {
    this(type, provider, null);
  }

  public EphemeralType(String type, ProviderType provider, @Nullable BlockType blockType) {
    super(Constants.HCL_EPHEMERAL_IDENTIFIER, 2, blockType, HclTypeModelKt.withDefaults(blockType, TfTypeModel.AbstractEphemeralResource));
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
}
