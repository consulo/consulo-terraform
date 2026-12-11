// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.RunConfiguration;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import org.intellij.terraform.install.TfToolType;

public abstract class TfToolConfigurationTypeBase implements ConfigurationType {

  public abstract ConfigurationFactory getBaseFactory();

  public abstract ConfigurationFactory getInitFactory();

  public abstract ConfigurationFactory getValidateFactory();

  public abstract ConfigurationFactory getPlanFactory();

  public abstract ConfigurationFactory getApplyFactory();

  public abstract ConfigurationFactory getDestroyFactory();

  public abstract String getActionGroupId();

  protected ConfigurationFactory createFactory(TfToolType tfToolType, TfCommand type) {
    return new ConfigurationFactory(this) {

      @Override
      public LocalizeValue getDisplayName() {
        return LocalizeValue.join(" ", LocalizeValue.of(tfToolType.getDisplayName()), type.getNameSuffix());
      }

      @Override
      public RunConfiguration createTemplateConfiguration(Project project) {
        TfToolsRunConfigurationBase configuration = TfToolConfigurationTypeBase.this.createConfiguration(this, project);
        String path = project.getBasePath();
        if (path != null) {
          configuration.setWorkingDirectory(path);
        }
        configuration.setCommandType(type);
        if (type == TfCommand.CUSTOM) {
          configuration.setProgramArguments("-help");
        }
        return configuration;
      }

      // The same like getDisplayName(), but not localized
      @Override
      public String getId() {
        return tfToolType.getDisplayName() + " " + type.getCommand();
      }

      @Override
      public boolean isApplicable(Project project) {
        return true;
      }
    };
  }

  protected abstract TfToolsRunConfigurationBase createConfiguration(ConfigurationFactory factory, Project project);
}
