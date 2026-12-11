// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.util;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.process.cmd.GeneralCommandLine;

@ServiceAPI(ComponentScope.APPLICATION)
public interface TfCommandLineService {

  GeneralCommandLine wrapCommandLine(GeneralCommandLine commandLine);

}
