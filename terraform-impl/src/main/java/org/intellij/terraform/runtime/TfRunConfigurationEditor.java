// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.configurable.ConfigurationException;
import consulo.disposer.Disposable;
import consulo.execution.configuration.fragment.RunConfigurationFragment;
import consulo.execution.configuration.fragment.RunConfigurationFragmentEditor;
import consulo.execution.configuration.fragment.RunConfigurationFragmentLayout;
import consulo.localize.LocalizeValue;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.process.cmd.ParametersListUtil;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.ComboBox;
import consulo.ui.TextBoxWithExpandAction;
import consulo.ui.annotation.RequiredUIAccess;
import org.intellij.terraform.install.TfToolType;

import java.util.List;

/**
 * The fragments of the Terraform/OpenTofu run configuration editor. Working directory, environment variables, logs and
 * "Before Launch" are the shared fragments of the platform.
 */
public final class TfRunConfigurationEditor {
  private TfRunConfigurationEditor() {
  }

  public static List<RunConfigurationFragment<?>> createFragments(TfToolType toolType) {
    return List.of(new GlobalOptionsFragment(toolType), new CommandFragment(), new ArgumentsFragment(toolType));
  }

  private static TextBoxWithExpandAction createCommandLineEditor(TfToolType toolType) {
    return TextBoxWithExpandAction.create(
      PlatformIconGroup.actionsShow(),
      HCLLocalize.terraformRunText(toolType.getBinaryName()).get(),
      ParametersListUtil.DEFAULT_LINE_PARSER,
      ParametersListUtil.DEFAULT_LINE_JOINER
    );
  }

  private static final class GlobalOptionsFragment implements RunConfigurationFragment<TfToolsRunConfigurationBase> {
    private final TfToolType toolType;

    private GlobalOptionsFragment(TfToolType toolType) {
      this.toolType = toolType;
    }

    @Override
    public String getId() {
      return "terraform.global.options";
    }

    @Override
    public LocalizeValue getName() {
      return HCLLocalize.terraformRunConfigurationGlobalOptionsFragment();
    }

    @Override
    public boolean isVisibleByDefault(TfToolsRunConfigurationBase target) {
      return target.getPassGlobalOptions();
    }

    @Override
    public void applyHidden(TfToolsRunConfigurationBase target) {
      target.setPassGlobalOptions(false);
    }

    @RequiredUIAccess
    @Override
    public RunConfigurationFragmentEditor<TfToolsRunConfigurationBase> createEditor(Project project, Disposable parent) {
      TextBoxWithExpandAction globalOptions = createCommandLineEditor(toolType);

      return new RunConfigurationFragmentEditor<>() {
        @RequiredUIAccess
        @Override
        public void addRows(RunConfigurationFragmentLayout layout) {
          layout.addLabeled(HCLLocalize.terraformRunConfigurationGlobalOptionsLabel(), globalOptions);
        }

        @RequiredUIAccess
        @Override
        public void reset(TfToolsRunConfigurationBase target) {
          globalOptions.setValue(target.getGlobalOptions());
        }

        @RequiredUIAccess
        @Override
        public void apply(TfToolsRunConfigurationBase target) {
          target.setPassGlobalOptions(true);
          String value = globalOptions.getValue();
          target.setGlobalOptions(value != null ? value : "");
        }
      };
    }
  }

  private static final class CommandFragment implements RunConfigurationFragment<TfToolsRunConfigurationBase> {
    @Override
    public String getId() {
      return "terraform.command";
    }

    @Override
    public LocalizeValue getName() {
      return HCLLocalize.terraformRunConfigurationCommandLabel();
    }

    @Override
    public boolean isRemovable() {
      return false;
    }

    @RequiredUIAccess
    @Override
    public RunConfigurationFragmentEditor<TfToolsRunConfigurationBase> createEditor(Project project, Disposable parent) {
      ComboBox<TfCommand> commandComboBox = ComboBox.create(TfCommand.values());
      commandComboBox.setTextRenderer(value -> {
        if (value == null || value == TfCommand.CUSTOM) {
          return HCLLocalize.terraformRunConfigurationCommandComboboxNoneItem();
        }
        return LocalizeValue.of(value.getCommand());
      });
      commandComboBox.setValue(TfCommand.CUSTOM);

      return new RunConfigurationFragmentEditor<>() {
        @RequiredUIAccess
        @Override
        public void addRows(RunConfigurationFragmentLayout layout) {
          layout.addLabeled(HCLLocalize.terraformRunConfigurationCommandLabel(), commandComboBox);
        }

        @RequiredUIAccess
        @Override
        public void reset(TfToolsRunConfigurationBase target) {
          commandComboBox.setValue(target.getCommandType());
        }

        @RequiredUIAccess
        @Override
        public void apply(TfToolsRunConfigurationBase target) {
          TfCommand value = commandComboBox.getValue();
          target.setCommandType(value != null ? value : TfCommand.CUSTOM);
        }
      };
    }
  }

  private static final class ArgumentsFragment implements RunConfigurationFragment<TfToolsRunConfigurationBase> {
    private final TfToolType toolType;

    private ArgumentsFragment(TfToolType toolType) {
      this.toolType = toolType;
    }

    @Override
    public String getId() {
      return "terraform.arguments";
    }

    @Override
    public LocalizeValue getName() {
      return HCLLocalize.terraformRunConfigurationArgumentsLabel();
    }

    @Override
    public boolean isRemovable() {
      return false;
    }

    @RequiredUIAccess
    @Override
    public RunConfigurationFragmentEditor<TfToolsRunConfigurationBase> createEditor(Project project, Disposable parent) {
      TextBoxWithExpandAction programArguments = createCommandLineEditor(toolType);

      return new RunConfigurationFragmentEditor<>() {
        @RequiredUIAccess
        @Override
        public void addRows(RunConfigurationFragmentLayout layout) {
          layout.addLabeled(HCLLocalize.terraformRunConfigurationArgumentsLabel(), programArguments);
        }

        @RequiredUIAccess
        @Override
        public void reset(TfToolsRunConfigurationBase target) {
          programArguments.setValue(target.getProgramArguments());
        }

        @RequiredUIAccess
        @Override
        public void apply(TfToolsRunConfigurationBase target) throws ConfigurationException {
          String value = programArguments.getValue();
          target.setProgramArguments(value != null ? value : "");
          // the command fragment is applied before this one
          if (target.getCommandType() == TfCommand.CUSTOM && target.getProgramArguments().isBlank()) {
            throw new ConfigurationException(HCLLocalize.terraformRunConfigurationArgumentsEmptyValidationText());
          }
        }
      };
    }
  }
}
