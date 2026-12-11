// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.util;

import consulo.application.Application;
import consulo.disposer.Disposer;
import consulo.execution.ExecutionHelper;
import consulo.execution.RunContentExecutor;
import consulo.execution.process.ExecutionMode;
import consulo.execution.process.ExecutionModes;
import consulo.ide.setting.ShowSettingsUtil;
import consulo.localize.LocalizeValue;
import consulo.logging.Logger;
import consulo.process.ExecutionException;
import consulo.process.NopProcessHandler;
import consulo.process.ProcessHandler;
import consulo.process.ProcessHandlerBuilder;
import consulo.process.cmd.GeneralCommandLine;
import consulo.process.cmd.ParametersList;
import consulo.process.event.ProcessEvent;
import consulo.process.event.ProcessListener;
import consulo.process.util.CapturingProcessAdapter;
import consulo.process.util.ProcessOutput;
import consulo.project.Project;
import consulo.project.ui.notification.Notification;
import consulo.project.ui.notification.NotificationAction;
import consulo.project.ui.notification.NotificationService;
import consulo.project.ui.notification.NotificationType;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.ex.action.AnActionEvent;
import consulo.util.lang.ObjectUtil;
import consulo.util.lang.StringUtil;
import consulo.util.lang.ref.Ref;
import org.intellij.terraform.config.TfConstants;
import org.intellij.terraform.install.TfToolType;
import org.intellij.terraform.runtime.TfToolConfigurable;
import org.jspecify.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@SuppressWarnings("unused")
public final class TfExecutor {
  private static final Logger LOGGER = Logger.getInstance(TfExecutor.class);
  private final Map<String, String> myExtraEnvironment = new HashMap<>();
  private final ParametersList myParameterList = new ParametersList();
  private final ProcessOutput myProcessOutput = new ProcessOutput();
  private final Project myProject;
  private @Nullable String myWorkDirectory;
  private boolean myShowOutputOnError;
  private boolean myShowNotificationsOnError;
  private boolean myShowNotificationsOnSuccess;
  private GeneralCommandLine.ParentEnvironmentType myParentEnvironmentType = GeneralCommandLine.ParentEnvironmentType.CONSOLE;
  // PTY command line is not available in the platform API, the flag is kept for API compatibility
  private boolean myPtyDisabled;
  private @Nullable String myExePath;
  private @Nullable String myPresentableName;
  private @Nullable ProcessHandler myProcessHandler;
  private final Collection<ProcessListener> myProcessListeners = new ArrayList<>();
  private final TfToolType myToolType;

  private TfExecutor(Project project, TfToolType toolType) {
    myProject = project;
    myToolType = toolType;
    myExePath = toolType.getToolSettings(project).getToolPath();
  }

  public static TfExecutor in(Project project, TfToolType toolType) {
    return new TfExecutor(project, toolType);
  }

  public TfExecutor withPresentableName(@Nullable String presentableName) {
    myPresentableName = presentableName;
    return this;
  }

  public TfExecutor withExePath(@Nullable String exePath) {
    myExePath = exePath;
    return this;
  }

  public TfExecutor withWorkDirectory(@Nullable String workDirectory) {
    myWorkDirectory = workDirectory;
    return this;
  }

  public TfExecutor withProcessListener(ProcessListener listener) {
    myProcessListeners.add(listener);
    return this;
  }

  public TfExecutor withExtraEnvironment(Map<String, String> environment) {
    myExtraEnvironment.putAll(environment);
    return this;
  }

  public TfExecutor withPassParentEnvironment(boolean passParentEnvironment) {
    myParentEnvironmentType = passParentEnvironment ? GeneralCommandLine.ParentEnvironmentType.CONSOLE
        : GeneralCommandLine.ParentEnvironmentType.NONE;
    return this;
  }

  public TfExecutor withParameterString(String parameterString) {
    myParameterList.addParametersString(parameterString);
    return this;
  }

  public TfExecutor withParameters(String... parameters) {
    myParameterList.addAll(parameters);
    return this;
  }

  public TfExecutor withParameters(List<String> parameters) {
    myParameterList.addAll(parameters);
    return this;
  }

  public TfExecutor showOutputOnError() {
    myShowOutputOnError = true;
    return this;
  }

  public TfExecutor disablePty() {
    myPtyDisabled = true;
    return this;
  }

  public TfExecutor showNotifications(boolean onError, boolean onSuccess) {
    myShowNotificationsOnError = onError;
    myShowNotificationsOnSuccess = onSuccess;
    return this;
  }

  public @Nullable String getWorkDirectory() {
    return myWorkDirectory;
  }

  public boolean execute() {
    return execute(new ExecutionModes.SameThreadMode(getPresentableName()));
  }

  public boolean execute(ExecutionMode executionMode) {
    Logger.getInstance(getClass()).assertTrue(myProcessHandler == null, "Process has already run with this executor instance");
    final Ref<Boolean> result = Ref.create(false);
    GeneralCommandLine commandLine = null;
    try {
      commandLine = createCommandLine();
      GeneralCommandLine finalCommandLine = Application.get().getInstance(TfCommandLineService.class).wrapCommandLine(commandLine);

      ProcessHandler processHandler = ProcessHandlerBuilder.create(finalCommandLine).killable().colored().build();
      myProcessHandler = processHandler;
      final HistoryProcessListener historyProcessListener = new HistoryProcessListener();
      processHandler.addProcessListener(historyProcessListener);
      for (ProcessListener listener : myProcessListeners) {
        processHandler.addProcessListener(listener);
      }

      CapturingProcessAdapter processAdapter = new CapturingProcessAdapter(myProcessOutput) {
        @Override
        public void processTerminated(ProcessEvent event) {
          super.processTerminated(event);
          boolean success = event.getExitCode() == 0 && myProcessOutput.getStderr().isEmpty();
          boolean nothingToShow = myProcessOutput.getStdout().isEmpty() && myProcessOutput.getStderr().isEmpty();
          boolean cancelledByUser = (event.getExitCode() == -1 || event.getExitCode() == 2) && nothingToShow;
          result.set(success);
          if (success) {
            if (myShowNotificationsOnSuccess) {
              showNotification(HCLLocalize.tfexecutorFinishedSuccessfullyNotificationText(), NotificationType.INFORMATION);
            }
          }
          else if (cancelledByUser) {
            if (myShowNotificationsOnError) {
              showNotification(HCLLocalize.tfexecutorInterruptedNotificationText(), NotificationType.WARNING);
            }
          }
          else if (myShowOutputOnError) {
            Application.get().invokeLater(() -> showOutput(historyProcessListener));
          }
        }
      };

      processHandler.addProcessListener(processAdapter);
      processHandler.startNotify();
      ExecutionHelper.executeExternalProcess(myProject, processHandler, executionMode, commandLine);

      LOGGER.debug("Finished `" + getPresentableName() + "` with result: " + result.get());
      return Boolean.TRUE.equals(result.get());
    }
    catch (ExecutionException e) {
      if (myShowOutputOnError) {
        ExecutionHelper.showErrors(myProject, Collections.singletonList(e), getPresentableName(), null);
      }
      if (myShowNotificationsOnError) {
        showNotification(LocalizeValue.of(StringUtil.notNullize(e.getMessage(), HCLLocalize.tfexecutorUnknownErrorNotificationText().get())),
                         NotificationType.ERROR);
      }
      String commandLineInfo = commandLine != null ? commandLine.getCommandLineString() : "not constructed";
      LOGGER.debug("Finished `" + getPresentableName() + "` with an exception. Commandline: " + commandLineInfo, e);
      return false;
    }
  }

  public @Nullable ProcessHandler getProcessHandler() {
    return myProcessHandler;
  }

  private void showNotification(final LocalizeValue message, final NotificationType type) {
    Application.get().invokeLater(
        () -> {
          String title = getPresentableName();
          Notification.Builder builder = NotificationService.getInstance()
            .newOfType(TfConstants.getNotificationGroup(), type)
            .title(LocalizeValue.of(title))
            .content(message);
          if (type == NotificationType.ERROR) {
            builder.addAction(new NotificationAction(HCLLocalize.terraformOpenSettings()) {
              @Override
              public void actionPerformed(AnActionEvent e, Notification notification) {
                ShowSettingsUtil.getInstance().showSettingsDialog(e.getData(Project.KEY), TfToolConfigurable.class);
              }
            });
          }
          builder.notify(myProject);
        });
  }

  private void showOutput(HistoryProcessListener historyProcessListener) {
    if (myShowOutputOnError) {
      // the original process is already terminated, replay its output in a console
      ProcessHandler outputHandler = new NopProcessHandler();
      RunContentExecutor runContentExecutor = new RunContentExecutor(myProject, outputHandler)
          .withTitle(getPresentableName())
          .withActivateToolWindow(myShowOutputOnError);
      Disposer.register(myProject, runContentExecutor);
      runContentExecutor.run();
      historyProcessListener.apply(outputHandler);
      outputHandler.destroyProcess();
    }
    if (myShowNotificationsOnError) {
      showNotification(HCLLocalize.tfexecutorFailedToRunNotificationText(), NotificationType.ERROR);
    }
  }

  public GeneralCommandLine createCommandLine() throws ExecutionException {
    // Project trust is not tracked by the platform: every project is treated as trusted
    String exePath = Objects.requireNonNull(myExePath);
    // WSL paths are not supported by the platform: the executable path is used as is
    GeneralCommandLine commandLine = new GeneralCommandLine();
    commandLine.withExePath(exePath);
    commandLine.getEnvironment().putAll(myExtraEnvironment);
    if (myWorkDirectory != null) {
      commandLine.withWorkingDirectory(Path.of(myWorkDirectory));
    }
    commandLine.addParameters(myParameterList.getList());
    commandLine.withParentEnvironmentType(myParentEnvironmentType);
    commandLine.withCharset(StandardCharsets.UTF_8);
    return commandLine;
  }

  String getPresentableName() {
    return ObjectUtil.notNull(myPresentableName, myToolType.getDisplayName());
  }
}
