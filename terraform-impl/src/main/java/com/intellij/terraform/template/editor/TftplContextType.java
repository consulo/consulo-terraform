// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import com.intellij.terraform.template.psi.TftplFile;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.editor.template.context.BaseTemplateContextType;
import consulo.language.editor.template.context.TemplateActionContext;
import consulo.terraform.localize.TftplLocalize;

@ExtensionImpl
public class TftplContextType extends BaseTemplateContextType {
  public TftplContextType() {
    super("TFTPL_TEMPLATE", TftplLocalize.liveTemplateContextName());
  }

  @Override
  public boolean isInContext(TemplateActionContext templateActionContext) {
    return templateActionContext.getFile().getOriginalFile() instanceof TftplFile;
  }
}
