// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.localize.LocalizeValue;
import consulo.terraform.icon.TerraformIconGroup;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.image.Image;
import org.jspecify.annotations.Nullable;

public enum TerraformTemplate {
  CONFIG("Config", HCLLocalize.actionNewTerraformFileDescription(), TerraformIconGroup.terraform()),
  COMPONENT("Component", HCLLocalize.actionNewComponentFileDescription(), TerraformIconGroup.terraform(), "tfcomponent"),
  DEPLOY("Deploy", HCLLocalize.actionNewDeployFileDescription(), TerraformIconGroup.terraform(), "tfdeploy"),

  TEST("Test", HCLLocalize.actionNewTestFileDescription(), TerraformIconGroup.terraformtest(), "tftest"),

  OPEN_TOFU("OpenTofu", HCLLocalize.actionNewTofuFileDescription(), TerraformIconGroup.opentofu()),

  TERRAGRUNT("Terragrunt Config", HCLLocalize.actionNewTerragruntFileDescription(), TerraformIconGroup.terragrunt(), "terragrunt"),
  TERRAGRUNT_STACK("Terragrunt Stack", HCLLocalize.actionNewTerragruntStackFileDescription(), TerraformIconGroup.terragrunt(), "terragrunt.stack");

  private final String templateName;
  private final LocalizeValue title;
  private final Image icon;
  private final @Nullable String fileNamePattern;

  TerraformTemplate(String templateName, LocalizeValue title, Image icon) {
    this(templateName, title, icon, null);
  }

  TerraformTemplate(String templateName, LocalizeValue title, Image icon, @Nullable String fileNamePattern) {
    this.templateName = templateName;
    this.title = title;
    this.icon = icon;
    this.fileNamePattern = fileNamePattern;
  }

  public String getTemplateName() {
    return templateName;
  }

  public LocalizeValue getTitle() {
    return title;
  }

  public Image getIcon() {
    return icon;
  }

  public @Nullable String getFileNamePattern() {
    return fileNamePattern;
  }
}
