// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi.template;

import consulo.language.ast.IElementType;

public class TftplTokenType extends IElementType {
  public TftplTokenType(String debugName) {
    super(debugName, TftplLanguage.INSTANCE);
  }
}
