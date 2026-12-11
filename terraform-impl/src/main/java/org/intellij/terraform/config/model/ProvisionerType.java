// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.intellij.terraform.config.Constants;

import java.util.List;

public class ProvisionerType extends BlockType {
  private final String type;

  public ProvisionerType(String type, List<PropertyOrBlockType> properties) {
    super(Constants.HCL_PROVISIONER_IDENTIFIER, 1, HclTypeModelKt.withDefaults(properties, TfTypeModel.AbstractResourceProvisioner));
    this.type = type;
  }

  public String getType() {
    return type;
  }

  @Override
  public String toString() {
    return "ProvisionerType (type='" + type + "')";
  }

  @Override
  public String getPresentableText() {
    return getLiteral() + " (" + type + ")";
  }
}
