// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.macros;

import consulo.annotation.component.ExtensionImpl;
import consulo.dataContext.DataContext;
import consulo.localize.LocalizeValue;
import consulo.pathMacro.Macro;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.install.TfToolType;
import org.intellij.terraform.runtime.TfProjectSettings;

@ExtensionImpl
public class TfExecutableMacro extends Macro {
  public static final String NAME = "TerraformExecPath";

  @Override
  public String getName() {
    return NAME;
  }

  @Override
  public LocalizeValue getDescription() {
    return HCLLocalize.terraformExecutableMacroDescription();
  }

  @Override
  public String expand(DataContext dataContext) throws ExecutionCancelledException {
    Project project = dataContext.getData(Project.KEY);
    if (project == null) return TfToolType.TERRAFORM.getBinaryName();
    // Consumers start a process with the expanded value.
    String toolPath = project.getInstance(TfProjectSettings.class).getToolPath();
    return toolPath.isEmpty() ? TfToolType.TERRAFORM.getBinaryName() : toolPath;
  }
}
