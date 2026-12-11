// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.execution.configuration.ConfigurationTypeUtil;
import org.intellij.terraform.install.TfToolType;
import org.intellij.terraform.opentofu.runtime.OpenTofuConfigurationType;
import org.jspecify.annotations.Nullable;

public final class TfToolConfigurationTypeBaseKt {
  private TfToolConfigurationTypeBaseKt() {
  }

  public static @Nullable TfToolConfigurationTypeBase tfRunConfigurationType(TfToolType toolType) {
    return switch (toolType) {
      case TERRAFORM -> ConfigurationTypeUtil.findConfigurationType(TfConfigurationType.class);
      case OPENTOFU -> ConfigurationTypeUtil.findConfigurationType(OpenTofuConfigurationType.class);
      default -> null;
    };
  }
}
