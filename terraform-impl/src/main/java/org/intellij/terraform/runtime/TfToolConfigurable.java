// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.annotation.component.ExtensionImpl;
import consulo.configurable.ConfigurationException;
import consulo.configurable.ProjectConfigurable;
import consulo.configurable.SimpleConfigurableByProperties;
import consulo.configurable.StandardConfigurableIds;
import consulo.disposer.Disposable;
import consulo.fileChooser.FileChooserDescriptorFactory;
import consulo.fileChooser.FileChooserTextBoxBuilder;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.Component;
import consulo.ui.TextBox;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.LabeledLayout;
import consulo.ui.layout.VerticalLayout;
import consulo.ui.util.FormBuilder;
import consulo.util.lang.StringUtil;
import jakarta.inject.Inject;
import org.intellij.terraform.install.TfExecutableTestButton;
import org.intellij.terraform.install.TfToolType;
import org.intellij.terraform.opentofu.runtime.OpenTofuProjectSettings;
import org.intellij.terraform.terragrunt.runtime.TerragruntProjectSettings;
import org.jspecify.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Project settings of the Terraform, OpenTofu and Terragrunt executables.
 */
@ExtensionImpl
public class TfToolConfigurable extends SimpleConfigurableByProperties implements ProjectConfigurable {

  private static final String CONFIGURABLE_ID = "reference.settings.dialog.project.terraform";

  private final Project project;

  private final TfProjectSettings terraformConfig;
  private final OpenTofuProjectSettings openTofuConfig;
  private final TerragruntProjectSettings terragruntConfig;

  private final List<FileChooserTextBoxBuilder.Controller> executorFields = new ArrayList<>();

  @Inject
  public TfToolConfigurable(Project project) {
    this.project = project;
    terraformConfig = TfProjectSettings.getInstance(project);
    openTofuConfig = OpenTofuProjectSettings.getInstance(project);
    terragruntConfig = TerragruntProjectSettings.getInstance(project);
  }

  @Override
  public String getId() {
    return CONFIGURABLE_ID;
  }

  @Override
  public @Nullable String getParentId() {
    // there is no "Tools" group
    return StandardConfigurableIds.EXECUTION_GROUP;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.terraformOpentofuSettingsLabel();
  }

  @Override
  public @Nullable String getHelpTopic() {
    return "terraform";
  }

  @RequiredUIAccess
  @Override
  protected Component createLayout(PropertyBuilder propertyBuilder, Disposable uiDisposable) {
    executorFields.clear();

    VerticalLayout layout = VerticalLayout.create();
    layout.add(LabeledLayout.create(HCLLocalize.terraformName(),
                                    executableToolSettingsPanel(propertyBuilder, terraformConfig, TfToolType.TERRAFORM, uiDisposable)));
    layout.add(LabeledLayout.create(HCLLocalize.opentofuName(),
                                    executableToolSettingsPanel(propertyBuilder, openTofuConfig, TfToolType.OPENTOFU, uiDisposable)));
    layout.add(LabeledLayout.create(HCLLocalize.terragruntName(),
                                    executableToolSettingsPanel(propertyBuilder, terragruntConfig, TfToolType.TERRAGRUNT, uiDisposable)));
    return layout;
  }

  @RequiredUIAccess
  private Component executableToolSettingsPanel(PropertyBuilder propertyBuilder,
                                                TfToolSettings settings,
                                                TfToolType type,
                                                Disposable parentDisposable) {
    FormBuilder builder = FormBuilder.create();

    FileChooserTextBoxBuilder.Controller executorField = FileChooserTextBoxBuilder.create(project)
      .fileChooserDescriptor(FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor())
      .uiDisposable(parentDisposable)
      .build();
    TextBox textBox = executorField.getComponent();
    textBox.withPlaceholder(type.getBinaryName());
    builder.addLabeled(HCLLocalize.toolSettingsExecutablePathLabel(type.getDisplayName()), textBox);
    propertyBuilder.add(executorField::getValue, executorField::setValue, settings::getToolPath, settings::setToolPath);
    executorFields.add(executorField);

    TfExecutableTestButton testButton = new TfExecutableTestButton(project, type, textBox, parentDisposable);
    builder.addBottom(testButton.getComponent());
    textBox.addValueListener(event -> testButton.updateTestButton(event.getValue()));

    return builder.build();
  }

  @RequiredUIAccess
  @Override
  protected void apply(LayoutWrapper component) throws ConfigurationException {
    for (FileChooserTextBoxBuilder.Controller field : executorFields) {
      String filePath = StringUtil.notNullize(field.getValue()).trim();
      // an empty path means the executable is detected on demand
      if (filePath.isEmpty()) continue;
      if (!isExist(filePath)) {
        throw new ConfigurationException(HCLLocalize.toolExecutorInvalidPath());
      }
      if (!TfToolPathDetectorKt.isValidExecutablePath(filePath)) {
        throw new ConfigurationException(HCLLocalize.toolExecutorNonExecutablePath());
      }
    }
    super.apply(component);
  }

  private static boolean isExist(String filePath) {
    try {
      return Files.exists(Path.of(filePath));
    }
    catch (InvalidPathException e) {
      return false;
    }
  }
}
