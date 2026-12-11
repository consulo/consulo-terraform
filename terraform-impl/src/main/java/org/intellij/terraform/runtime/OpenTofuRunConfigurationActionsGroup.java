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

import consulo.annotation.component.ActionImpl;
import consulo.annotation.component.ActionRef;
import consulo.application.dumb.DumbAware;
import consulo.ui.ex.action.DefaultActionGroup;

/**
 * The run template actions shown in the gutter of the first block of a file, see {@link TfRunLineMarkerContributor}.
 */
@ActionImpl(
  id = "OpenTofuRunConfigurationActions",
  children = {
    @ActionRef(type = InitAction.class),
    @ActionRef(type = ValidateAction.class),
    @ActionRef(type = PlanAction.class),
    @ActionRef(type = ApplyAction.class),
    @ActionRef(type = DestroyAction.class)
  }
)
public class OpenTofuRunConfigurationActionsGroup extends DefaultActionGroup implements DumbAware {
}
