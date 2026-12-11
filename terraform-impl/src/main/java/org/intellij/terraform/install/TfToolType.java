// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.install;

import consulo.project.Project;
import org.intellij.terraform.opentofu.runtime.OpenTofuProjectSettings;
import org.intellij.terraform.runtime.TfProjectSettings;
import org.intellij.terraform.runtime.TfToolSettings;
import org.intellij.terraform.terragrunt.runtime.TerragruntProjectSettings;

/**
 * Downloading the binary of a tool (the latest version lookup, the download URL, the installation directory) is not supported.
 */
public enum TfToolType {
  TERRAFORM("terraform", "Terraform") {
    @Override
    public TfToolSettings getToolSettings(Project project) {
      return project.getInstance(TfProjectSettings.class);
    }
  },
  OPENTOFU("tofu", "OpenTofu") {
    @Override
    public TfToolSettings getToolSettings(Project project) {
      return project.getInstance(OpenTofuProjectSettings.class);
    }
  },
  TERRAGRUNT("terragrunt", "Terragrunt") {
    @Override
    public TfToolSettings getToolSettings(Project project) {
      return project.getInstance(TerragruntProjectSettings.class);
    }
  };

  private final String executableName;
  private final String displayName;

  TfToolType(String executableName, String displayName) {
    this.executableName = executableName;
    this.displayName = displayName;
  }

  public String getExecutableName() {
    return executableName;
  }

  public String getDisplayName() {
    return displayName;
  }

  public String getBinaryName() {
    return TfToolsUtilKt.getBinaryName(executableName);
  }

  public abstract TfToolSettings getToolSettings(Project project);
}
