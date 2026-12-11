// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.util;

import consulo.annotation.component.ServiceImpl;
import consulo.process.cmd.GeneralCommandLine;
import jakarta.inject.Singleton;

@Singleton
@ServiceImpl
public class TfCommandLineServiceImpl implements TfCommandLineService {
  @Override
  public GeneralCommandLine wrapCommandLine(GeneralCommandLine commandLine) {
    return commandLine;
  }
}
