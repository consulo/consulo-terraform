// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

import consulo.language.ast.IElementType;

public class HILTokenType extends IElementType {
  public HILTokenType(String debugName) {
    super(debugName, HILLanguage.INSTANCE);
  }
}
