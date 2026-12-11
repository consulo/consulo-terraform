// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

public class ProvisionerLoaderV2 extends ProvisionerLoader {
  public ProvisionerLoaderV2() {
    super(BaseLoaderV2.INSTANCE);
  }

  @Override
  public boolean isSupportedVersion(String version) {
    return version.equals(base.getVersion());
  }
}
