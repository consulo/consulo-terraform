// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.execution.configuration.ConfigurationFactory;
import consulo.project.Project;
import consulo.terraform.icon.TerraformIconGroup;
import consulo.ui.image.Image;
import org.intellij.terraform.install.TfToolType;
import org.jspecify.annotations.Nullable;

import java.util.List;

public class TfRunConfiguration extends TfToolsRunConfigurationBase {

  public TfRunConfiguration(Project project,
                            ConfigurationFactory factory,
                            @Nullable String name,
                            List<String> envFilePaths) {
    super(project, factory, name, envFilePaths, TfToolType.TERRAFORM);
  }

  @Override
  public Image getIcon() {
    return TerraformIconGroup.terraform();
  }
}
