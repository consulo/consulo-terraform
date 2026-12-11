// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.install;

import consulo.platform.Platform;
import consulo.process.ExecutionException;
import consulo.process.cmd.GeneralCommandLine;
import consulo.process.util.CapturingProcessUtil;
import consulo.process.util.ProcessOutput;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;

public final class TfToolsUtilKt {
  private TfToolsUtilKt() {
  }

  public static String getBinaryName(String executableName) {
    return Platform.current().os().isWindows()
           ? executableName + ".exe"
           : executableName;
  }

  /**
   * Runs {@code <exePath> --version} and returns its output. Blocks: call it from a background thread.
   */
  public static String getToolVersion(Project project, TfToolType tool, String exePath) throws ExecutionException {
    GeneralCommandLine commandLine = new GeneralCommandLine(exePath, "--version");
    if (project.getBasePath() != null) {
      commandLine.setWorkDirectory(project.getBasePath());
    }

    ProcessOutput output = CapturingProcessUtil.execAndGetOutput(commandLine);
    String version = output.getStdout();

    if (version.isEmpty()) {
      throw new RuntimeException(HCLLocalize.toolExecutorVersionError(tool.getDisplayName()).get());
    }
    return version;
  }
}
