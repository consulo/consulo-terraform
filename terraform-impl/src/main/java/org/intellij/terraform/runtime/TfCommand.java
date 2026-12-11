// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;

public enum TfCommand {
  INIT("init"),
  VALIDATE("validate"),
  PLAN("plan"),
  APPLY("apply"),
  DESTROY("destroy"),
  CUSTOM("");

  private final String command;

  TfCommand(String command) {
    this.command = command;
  }

  public String getCommand() {
    return command;
  }

  /**
   * Message of the {@code terraform.run.configuration.<command>.name.suffix} key, {@code custom} for {@link #CUSTOM}.
   */
  public LocalizeValue getNameSuffix() {
    return switch (this) {
      case INIT -> HCLLocalize.terraformRunConfigurationInitNameSuffix();
      case VALIDATE -> HCLLocalize.terraformRunConfigurationValidateNameSuffix();
      case PLAN -> HCLLocalize.terraformRunConfigurationPlanNameSuffix();
      case APPLY -> HCLLocalize.terraformRunConfigurationApplyNameSuffix();
      case DESTROY -> HCLLocalize.terraformRunConfigurationDestroyNameSuffix();
      case CUSTOM -> HCLLocalize.terraformRunConfigurationCustomNameSuffix();
    };
  }
}
