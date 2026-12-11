/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.intellij.terraform.runtime;

import com.dslplatform.json.CompiledJson;
import consulo.execution.configuration.RunConfigurationOptions;
import consulo.util.xml.serializer.annotation.Attribute;

/**
 * The own state of a {@link TfToolsRunConfigurationBase}: the command, the global options and the arguments.
 * Working directory and environment are kept by the shared fragments.
 */
@CompiledJson
public class TfToolsRunConfigurationOptions extends RunConfigurationOptions {
  private String myCommandType = TfCommand.CUSTOM.name();
  private String myGlobalOptions = "";
  private boolean myPassGlobalOptions = false;
  private String myProgramArguments = "";

  @Attribute("commandType")
  public String getCommandType() {
    return myCommandType;
  }

  public void setCommandType(String commandType) {
    myCommandType = commandType;
  }

  @Attribute("globalOptions")
  public String getGlobalOptions() {
    return myGlobalOptions;
  }

  public void setGlobalOptions(String globalOptions) {
    myGlobalOptions = globalOptions;
  }

  @Attribute("passGlobalOptions")
  public boolean isPassGlobalOptions() {
    return myPassGlobalOptions;
  }

  public void setPassGlobalOptions(boolean passGlobalOptions) {
    myPassGlobalOptions = passGlobalOptions;
  }

  @Attribute("programArguments")
  public String getProgramArguments() {
    return myProgramArguments;
  }

  public void setProgramArguments(String programArguments) {
    myProgramArguments = programArguments;
  }
}
