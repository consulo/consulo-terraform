// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

public class ProvisionerLoaderV1 extends ProvisionerLoader {
  public ProvisionerLoaderV1() {
    super(BaseLoaderV1.INSTANCE);
  }

  @Override
  public boolean isSupportedVersion(String version) {
    return version.equals(base.getVersion());
  }
}
