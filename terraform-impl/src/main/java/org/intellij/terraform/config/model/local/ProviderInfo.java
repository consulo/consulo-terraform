// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.local;

import consulo.util.lang.StringUtil;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.model.ProviderType;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.jspecify.annotations.Nullable;

public class ProviderInfo {
  private final @Nullable String name;
  private final @Nullable String namespace;
  private final String fullName;
  private final String version;

  public ProviderInfo(HCLBlock block) {
    ProviderType.ProviderCoordinates coordinates = ProviderType.parseCoordinates(block.getName());
    this.name = coordinates.getName();
    this.namespace = coordinates.getNamespace();
    fullName = namespace + "/" + name;
    HCLObject object = block.getObject();
    if (object != null) {
      String providerVersion = null;
      for (HCLProperty property : object.getPropertyList()) {
        if (property.getName().equals(Constants.HCL_VERSION_IDENTIFIER)) {
          HCLExpression value = property.getValue();
          providerVersion = value != null ? value.getText() : null;
          break;
        }
      }
      version = StringUtil.unquoteString(providerVersion != null ? providerVersion : Constants.LATEST_VERSION);
    }
    else {
      version = Constants.LATEST_VERSION;
    }
  }

  public @Nullable String getName() {
    return name;
  }

  public @Nullable String getNamespace() {
    return namespace;
  }

  public String getFullName() {
    return fullName;
  }

  public String getVersion() {
    return version;
  }
}
