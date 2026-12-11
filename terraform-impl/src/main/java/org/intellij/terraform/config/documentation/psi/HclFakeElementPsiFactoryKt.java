// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.documentation.psi;

import consulo.util.dataholder.Key;
import org.intellij.terraform.config.model.ProviderType;

public final class HclFakeElementPsiFactoryKt {
  public static final Key<ProviderType> FAKE_PROVIDER_KEY = Key.create("org.intellij.terraform.config.documentation.psi.provider");

  private HclFakeElementPsiFactoryKt() {
  }
}
