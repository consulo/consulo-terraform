// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.annotation.component.ExtensionImpl;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.icon.TerraformIconGroup;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.image.Image;
import org.intellij.terraform.install.TfToolType;

import java.util.List;

@ExtensionImpl
public class TfConfigurationType extends TfToolConfigurationTypeBase {

  public static final String TF_RUN_CONFIGURATION_ID = "TerraformConfigurationType";

  private final ConfigurationFactory baseFactory = createFactory(TfToolType.TERRAFORM, TfCommand.CUSTOM);
  private final ConfigurationFactory initFactory = createFactory(TfToolType.TERRAFORM, TfCommand.INIT);
  private final ConfigurationFactory validateFactory = createFactory(TfToolType.TERRAFORM, TfCommand.VALIDATE);
  private final ConfigurationFactory planFactory = createFactory(TfToolType.TERRAFORM, TfCommand.PLAN);
  private final ConfigurationFactory applyFactory = createFactory(TfToolType.TERRAFORM, TfCommand.APPLY);
  private final ConfigurationFactory destroyFactory = createFactory(TfToolType.TERRAFORM, TfCommand.DESTROY);

  @Override
  public ConfigurationFactory getBaseFactory() {
    return baseFactory;
  }

  @Override
  public ConfigurationFactory getInitFactory() {
    return initFactory;
  }

  @Override
  public ConfigurationFactory getValidateFactory() {
    return validateFactory;
  }

  @Override
  public ConfigurationFactory getPlanFactory() {
    return planFactory;
  }

  @Override
  public ConfigurationFactory getApplyFactory() {
    return applyFactory;
  }

  @Override
  public ConfigurationFactory getDestroyFactory() {
    return destroyFactory;
  }

  @Override
  public String getActionGroupId() {
    return "TfRunConfigurationActions";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.terraformName();
  }

  @Override
  public LocalizeValue getConfigurationTypeDescription() {
    return HCLLocalize.terraformConfigurationTypeDescription(TfToolType.TERRAFORM.getDisplayName());
  }

  @Override
  public Image getIcon() {
    return TerraformIconGroup.terraform();
  }

  @Override
  public ConfigurationFactory[] getConfigurationFactories() {
    return new ConfigurationFactory[]{baseFactory, initFactory, validateFactory, planFactory, applyFactory, destroyFactory};
  }

  @Override
  public String getId() {
    return TF_RUN_CONFIGURATION_ID;
  }

  @Override
  protected TfToolsRunConfigurationBase createConfiguration(ConfigurationFactory factory, Project project) {
    return new TfRunConfiguration(project, factory, "", List.of());
  }

  // The type id conversion of configurations stored by older versions (RunConfigurationConverter) is not ported:
  // there is no such converter extension.
}
