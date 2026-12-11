// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl;

import consulo.language.ast.IFileElementType;

import java.util.EnumSet;

public final class HCLParserDefinitionKt {
  private HCLParserDefinitionKt() {
  }

  private static class FileHolder {
    static final IFileElementType FILE = new IFileElementType(HCLLanguage.INSTANCE);
  }

  static IFileElementType getFILE() {
    return FileHolder.FILE;
  }

  public static HCLLexer createHclLexer() {
    return new HCLLexer(EnumSet.of(HCLCapability.INTERPOLATION_LANGUAGE));
  }
}
