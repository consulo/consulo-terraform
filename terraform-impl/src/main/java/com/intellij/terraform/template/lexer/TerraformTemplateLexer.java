// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.lexer;

import org.intellij.terraform.TfFlexAdapter;

public class TerraformTemplateLexer extends TfFlexAdapter {
  public TerraformTemplateLexer() {
    super(new _TerraformTemplateLexer());
  }
}
