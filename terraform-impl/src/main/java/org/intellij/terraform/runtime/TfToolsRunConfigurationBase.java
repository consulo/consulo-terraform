// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.application.dumb.DumbAware;
import consulo.application.progress.ProgressManager;
import consulo.execution.RuntimeConfigurationException;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.EnvironmentAware;
import consulo.execution.configuration.LegacyRunConfigurationConverter;
import consulo.execution.configuration.RunConfigurationBase;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.configuration.WorkingDirectoryAware;
import consulo.execution.configuration.fragment.EnvironmentFragmentState;
import consulo.execution.configuration.fragment.RunConfigurationFragment;
import consulo.execution.configuration.fragment.WorkingDirectoryFragmentState;
import consulo.execution.executor.Executor;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.logging.Logger;
import consulo.platform.base.localize.CommonLocalize;
import consulo.process.ExecutionException;
import consulo.project.Project;
import consulo.project.macro.ProjectPathMacroManager;
import consulo.terraform.localize.HCLLocalize;
import consulo.util.lang.StringUtil;
import consulo.util.lang.function.ThrowableSupplier;
import org.intellij.terraform.install.TfToolType;
import org.jspecify.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public abstract class TfToolsRunConfigurationBase extends RunConfigurationBase
  implements WorkingDirectoryAware, EnvironmentAware, DumbAware {

  private static final Logger LOG = Logger.getInstance(TfToolsRunConfigurationBase.class);

  private List<String> envFilePaths;
  private final TfToolType toolType;

  protected TfToolsRunConfigurationBase(Project project,
                                        ConfigurationFactory factory,
                                        @Nullable String name,
                                        List<String> envFilePaths,
                                        TfToolType toolType) {
    super(project, factory, name != null ? name : "");
    this.envFilePaths = envFilePaths;
    this.toolType = toolType;
    String basePath = project.getBasePath();
    setWorkingDirectory(basePath != null ? basePath : "");
  }

  public TfToolType getToolType() {
    return toolType;
  }

  public List<String> getEnvFilePaths() {
    return envFilePaths;
  }

  public void setEnvFilePaths(List<String> envFilePaths) {
    this.envFilePaths = envFilePaths;
  }

  @Override
  protected Class<TfToolsRunConfigurationOptions> getOptionsClass() {
    return TfToolsRunConfigurationOptions.class;
  }

  @Override
  public TfToolsRunConfigurationOptions getOptions() {
    return (TfToolsRunConfigurationOptions)super.getOptions();
  }

  @Override
  public List<RunConfigurationFragment<?>> createFragments() {
    return TfRunConfigurationEditor.createFragments(toolType);
  }

  public TfCommand getCommandType() {
    try {
      return TfCommand.valueOf(getOptions().getCommandType());
    }
    catch (IllegalArgumentException e) {
      return TfCommand.CUSTOM;
    }
  }

  public void setCommandType(TfCommand commandType) {
    getOptions().setCommandType(commandType.name());
  }

  public String getGlobalOptions() {
    return getOptions().getGlobalOptions();
  }

  public void setGlobalOptions(String globalOptions) {
    getOptions().setGlobalOptions(globalOptions);
  }

  public boolean getPassGlobalOptions() {
    return getOptions().isPassGlobalOptions();
  }

  public void setPassGlobalOptions(boolean passGlobalOptions) {
    getOptions().setPassGlobalOptions(passGlobalOptions);
  }

  public String getProgramArguments() {
    return getOptions().getProgramArguments();
  }

  public void setProgramArguments(String programArguments) {
    getOptions().setProgramArguments(programArguments);
  }

  private String getToolPath() {
    return toolType.getToolSettings(getProject()).getToolPath();
  }

  @Override
  public @Nullable RunProfileState getState(Executor executor, ExecutionEnvironment env) throws ExecutionException {
    try {
      checkWorkingDirAndThrow();
    }
    catch (Exception e) {
      LOG.debug("Run configuration state failure for tool: " + toolType.getDisplayName() + " folder " + getWorkingDirectory() +
                ", command: " + getCommandType(), e);
      throw new ExecutionException(StringUtil.notNullize(e.getMessage()), e);
    }
    return new TfToolCommandLineState(getProject(), this, env, toolType);
  }

  @Override
  public void checkConfiguration() throws RuntimeConfigurationException {
    checkWorkingDirAndThrow();
    checkExecutableAndThrow();
  }

  private void checkExecutableAndThrow() throws RuntimeConfigurationException {
    String toolPath = getToolPath();
    if (!TfToolPathDetectorKt.isValidExecutablePath(toolPath)) {
      RuntimeConfigurationException exception = new RuntimeConfigurationException(
        HCLLocalize.runConfigurationTerraformPathIncorrect(toolPath.isEmpty() ? toolType.getExecutableName() : toolPath, toolType.getDisplayName()),
        CommonLocalize.titleError()
      );
      Project project = getProject();
      exception.setQuickFix(() -> {
        ProgressManager.getInstance().runProcessWithProgressSynchronously(
          (ThrowableSupplier<Boolean, RuntimeException>)() -> TfToolPathDetector.getInstance(project).detectAndVerifyTool(toolType, true),
          HCLLocalize.progressTitleDetectingTerraformExecutable(toolType.getDisplayName()),
          true,
          project
        );
      });
      throw exception;
    }
  }

  private void checkWorkingDirAndThrow() throws RuntimeConfigurationException {
    Project project = getProject();
    String workingDirectory = getWorkingDirectory();
    if (workingDirectory == null || workingDirectory.isEmpty()) {
      RuntimeConfigurationException exception = new RuntimeConfigurationException(HCLLocalize.runConfigurationNoWorkingDirectorySpecified());
      exception.setQuickFix(() -> setWorkingDirectory(project.getBasePath()));
      throw exception;
    }

    String expandedWorkingDir = ProjectPathMacroManager.getInstance(project).expandPath(workingDirectory);
    Path workDirPath;
    try {
      workDirPath = Path.of(expandedWorkingDir);
    }
    catch (InvalidPathException e) {
      throw new RuntimeConfigurationException(HCLLocalize.runConfigurationNoWorkingDirectorySpecified());
    }
    if (!Files.exists(workDirPath) || !Files.isDirectory(workDirPath)) {
      RuntimeConfigurationException exception = new RuntimeConfigurationException(HCLLocalize.runConfigurationWorkingDirectoryDoesntExist(expandedWorkingDir));
      exception.setQuickFix(() -> setWorkingDirectory(project.getBasePath()));
      throw exception;
    }
  }

  public String getProgramParameters() {
    return Stream.of(
        getPassGlobalOptions() ? getGlobalOptions() : "",
        getCommandType().getCommand(),
        getProgramArguments()
      )
      .map(String::trim)
      .collect(Collectors.joining(" "))
      .trim();
  }

  @Override
  protected void convertLegacyState(LegacyRunConfigurationConverter converter) {
    super.convertLegacyState(converter);

    TfToolsRunConfigurationLegacyState old = converter.readXml(TfToolsRunConfigurationLegacyState.class);

    TfToolsRunConfigurationOptions options = new TfToolsRunConfigurationOptions();
    if (old.commandType != null) {
      options.setCommandType(old.commandType);
    }
    options.setGlobalOptions(StringUtil.notNullize(old.globalOptions));
    options.setPassGlobalOptions(old.passGlobalOptions);
    options.setProgramArguments(StringUtil.notNullize(old.programArguments));
    converter.setOptions(options);

    converter.addFragment(new WorkingDirectoryFragmentState(old.workingDirectory));
    converter.addFragment(new EnvironmentFragmentState(converter.readEnvs(), old.passParentEnvs));
  }
}
