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

import org.jspecify.annotations.Nullable;

/**
 * The {@code <option name value>} entries a Terraform/OpenTofu configuration wrote before the fragment model.
 */
public class TfToolsRunConfigurationLegacyState {
  public @Nullable String commandType;
  public @Nullable String globalOptions;
  public boolean passGlobalOptions;
  public @Nullable String programArguments;
  public @Nullable String workingDirectory;
  public boolean passParentEnvs = true;
}
