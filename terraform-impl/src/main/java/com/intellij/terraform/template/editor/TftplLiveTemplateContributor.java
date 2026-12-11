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
package com.intellij.terraform.template.editor;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.editor.template.LiveTemplateContributor;
import consulo.localize.LocalizeValue;

/**
 * Default live templates for Terraform templates (.tftpl): the {@code for} and {@code if} directives.
 */
@ExtensionImpl
public class TftplLiveTemplateContributor implements LiveTemplateContributor {
  @Override
  public String groupId() {
    return "terraformtemplate";
  }

  @Override
  public LocalizeValue groupName() {
    return LocalizeValue.localizeTODO("Terraform Template");
  }

  @Override
  public void contribute(Factory factory) {
    try (Builder builder = factory.newBuilder("terraformtemplateFor",
                                              "for",
                                              "%{~ for $LOOP_VARIABLE$ in $PROVIDED_VARIABLE$ ~}\n  $END$\n%{~ endfor ~}",
                                              LocalizeValue.localizeTODO(".tftpl FOR loop"))) {
      builder.withVariable("LOOP_VARIABLE", "", "variable", true);
      builder.withVariable("PROVIDED_VARIABLE", "complete()", "", true);

      builder.withContext(TftplContextType.class, true);
    }

    try (Builder builder = factory.newBuilder("terraformtemplateIf",
                                              "if",
                                              "%{~ if $CONDITION_EXPRESSION$ ~}\n  $END$\n%{~ endif ~}",
                                              LocalizeValue.localizeTODO(".tftpl IF condition"))) {
      builder.withVariable("CONDITION_EXPRESSION", "complete()", "", true);

      builder.withContext(TftplContextType.class, true);
    }
  }
}
