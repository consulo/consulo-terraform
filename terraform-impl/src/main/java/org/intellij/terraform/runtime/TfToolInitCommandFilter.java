// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.execution.ui.console.Filter;
import consulo.project.Project;
import org.intellij.terraform.config.actions.TfActionService;
import org.intellij.terraform.install.TfToolType;
import org.jspecify.annotations.Nullable;

class TfToolInitCommandFilter implements Filter {
  private final Project project;
  private final String directory;
  private final String command;

  TfToolInitCommandFilter(Project project, String directory, TfToolType toolType) {
    this.project = project;
    this.directory = directory;
    this.command = toolType.getBinaryName() + " init";
  }

  @Override
  public @Nullable Result applyFilter(String line, int entireLength) {
    if (!line.contains(command)) return null;
    int startOffset = line.indexOf(command);
    if (startOffset < 0) return null;
    return new Result(entireLength - line.length() + startOffset,
                      entireLength - line.length() + startOffset + command.length(),
                      p -> project.getInstance(TfActionService.class).scheduleTerraformInit(directory, true));
  }
}
