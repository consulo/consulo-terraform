// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.intellij.terraform.config.Constants;

import java.util.List;

public class ModuleType extends BlockType {
  private final String name;

  public ModuleType(String name, List<PropertyOrBlockType> properties) {
    super(Constants.HCL_MODULE_IDENTIFIER, 1, HclTypeModelKt.withDefaults(properties, TfTypeModel.Module));
    this.name = name;
  }

  @Override
  public String getName() {
    return name;
  }

  @Override
  public String toString() {
    return "ModuleType (name='" + name + "')";
  }

  @Override
  public String getPresentableText() {
    return getLiteral() + " (" + name + ")";
  }
}
