// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu.runtime;

import consulo.annotation.component.ExtensionImpl;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.icon.TerraformIconGroup;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.image.Image;
import org.intellij.terraform.install.TfToolType;
import org.intellij.terraform.runtime.TfCommand;
import org.intellij.terraform.runtime.TfToolConfigurationTypeBase;
import org.intellij.terraform.runtime.TfToolsRunConfigurationBase;

import java.util.List;

@ExtensionImpl
public class OpenTofuConfigurationType extends TfToolConfigurationTypeBase {

  private static final String TF_RUN_CONFIGURATION_ID = "OpenTofuConfigurationType";

  private final ConfigurationFactory baseFactory = createFactory(TfToolType.OPENTOFU, TfCommand.CUSTOM);
  private final ConfigurationFactory initFactory = createFactory(TfToolType.OPENTOFU, TfCommand.INIT);
  private final ConfigurationFactory validateFactory = createFactory(TfToolType.OPENTOFU, TfCommand.VALIDATE);
  private final ConfigurationFactory planFactory = createFactory(TfToolType.OPENTOFU, TfCommand.PLAN);
  private final ConfigurationFactory applyFactory = createFactory(TfToolType.OPENTOFU, TfCommand.APPLY);
  private final ConfigurationFactory destroyFactory = createFactory(TfToolType.OPENTOFU, TfCommand.DESTROY);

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
    return "OpenTofuRunConfigurationActions";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.opentofuName();
  }

  @Override
  public LocalizeValue getConfigurationTypeDescription() {
    return HCLLocalize.terraformConfigurationTypeDescription(TfToolType.OPENTOFU.getDisplayName());
  }

  @Override
  public Image getIcon() {
    return TerraformIconGroup.opentofu();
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
    return new OpenTofuRunConfiguration(project, factory, "", List.of());
  }
}
