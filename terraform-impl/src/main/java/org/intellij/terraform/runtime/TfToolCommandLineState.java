// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.application.Application;
import consulo.application.progress.ProgressManager;
import consulo.component.ProcessCanceledException;
import consulo.execution.DefaultExecutionResult;
import consulo.execution.ExecutionResult;
import consulo.execution.configuration.CommandLineState;
import consulo.execution.executor.Executor;
import consulo.execution.process.ProcessTerminatedListener;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.execution.runner.ProgramRunner;
import consulo.execution.ui.console.ConsoleView;
import consulo.process.ExecutionException;
import consulo.process.ProcessHandler;
import consulo.process.ProcessHandlerBuilderFactory;
import consulo.process.cmd.GeneralCommandLine;
import consulo.process.cmd.SimpleProgramParameters;
import consulo.process.local.EnvironmentUtil;
import consulo.project.Project;
import consulo.project.macro.ProjectPathMacroManager;
import consulo.terraform.localize.HCLLocalize;
import consulo.util.lang.StringUtil;
import consulo.util.lang.function.ThrowableSupplier;
import org.intellij.terraform.config.util.TfExecutor;
import org.intellij.terraform.install.TfToolType;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class TfToolCommandLineState extends CommandLineState {
  private final Project project;
  private final TfToolsRunConfigurationBase configParams;
  private final TfToolType toolType;

  public TfToolCommandLineState(Project project,
                                TfToolsRunConfigurationBase configParams,
                                ExecutionEnvironment env,
                                TfToolType toolType) {
    super(env);
    this.project = project;
    this.configParams = configParams;
    this.toolType = toolType;
  }

  public TfToolType getToolType() {
    return toolType;
  }

  @Override
  public ExecutionResult execute(Executor executor, ProgramRunner runner) throws ExecutionException {
    if (Application.get().isUnitTestMode()) {
      return new DefaultExecutionResult();
    }

    Boolean isToolDetected = ProgressManager.getInstance().runProcessWithProgressSynchronously(
      (ThrowableSupplier<Boolean, RuntimeException>)() -> TfToolPathDetector.getInstance(project).detectAndVerifyTool(toolType, false),
      HCLLocalize.progressTitleDetectingTerraformExecutable(toolType.getDisplayName()),
      true,
      project
    );
    if (isToolDetected == null || !isToolDetected) {
      TfToolPathDetectorKt.showIncorrectPathNotification(project, toolType);
      throw new ProcessCanceledException();
    }
    return super.execute(executor, runner);
  }

  @Override
  protected ProcessHandler startProcess() throws ExecutionException {
    ProcessHandler handler = Application.get().getInstance(ProcessHandlerBuilderFactory.class)
      .newBuilder(createCommandLine())
      .colored()
      .killable()
      .build();
    ProcessTerminatedListener.attach(handler);
    return handler;
  }

  @Override
  protected @Nullable ConsoleView createConsole(Executor executor) throws ExecutionException {
    ConsoleView consoleView = super.createConsole(executor);
    if (consoleView == null) return null;
    consoleView.addMessageFilter(new TfToolInitCommandFilter(project, StringUtil.notNullize(getParameters().getWorkingDirectory()), toolType));
    return consoleView;
  }

  private GeneralCommandLine createCommandLine() throws ExecutionException {
    SimpleProgramParameters parameters = getParameters();

    return TfExecutor.in(project, toolType)
      .withPresentableName(HCLLocalize.terraformRunConfigurationName(toolType.getDisplayName()).get())
      .withWorkDirectory(parameters.getWorkingDirectory())
      .withParameters(parameters.getProgramParametersList().getParameters())
      .withPassParentEnvironment(parameters.isPassParentEnvs())
      .withExtraEnvironment(handleEnvVar(parameters.getEnv()))
      .showOutputOnError()
      .createCommandLine();
  }

  private SimpleProgramParameters getParameters() {
    SimpleProgramParameters params = new SimpleProgramParameters();

    // macros are expanded the same way as for any other program run configuration
    ProjectPathMacroManager macroManager = ProjectPathMacroManager.getInstance(project);
    params.getProgramParametersList().addParametersString(macroManager.expandPath(configParams.getProgramParameters()));

    String workingDirectory = configParams.getWorkingDirectory();
    if (StringUtil.isEmptyOrSpaces(workingDirectory)) {
      workingDirectory = project.getBasePath();
    }
    if (workingDirectory != null) {
      params.setWorkingDirectory(macroManager.expandPath(workingDirectory));
    }

    Map<String, String> envs = new HashMap<>(configParams.getEnvs());
    EnvironmentUtil.inlineParentOccurrences(envs);
    for (Map.Entry<String, String> each : envs.entrySet()) {
      each.setValue(macroManager.expandPath(each.getValue()));
    }
    params.setEnv(envs);
    params.setPassParentEnvs(configParams.isPassParentEnvs());

    return params;
  }

  private static Map<String, String> handleEnvVar(Map<String, String> envs) {
    Map<String, String> result = new LinkedHashMap<>();
    for (Map.Entry<String, String> entry : envs.entrySet()) {
      String value = entry.getValue();
      if (value.startsWith("$")) {
        String systemValue = System.getenv(value.substring(1));
        result.put(entry.getKey(), systemValue != null ? systemValue : value);
      }
      else {
        result.put(entry.getKey(), value);
      }
    }
    return result;
  }
}
