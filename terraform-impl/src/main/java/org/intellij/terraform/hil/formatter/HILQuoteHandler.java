// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.formatter;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.action.LanguageQuoteHandler;
import consulo.language.editor.action.SimpleTokenSetQuoteHandler;
import org.intellij.terraform.hil.HILLanguage;
import org.intellij.terraform.hil.HILTokenTypes;

@ExtensionImpl
public class HILQuoteHandler extends SimpleTokenSetQuoteHandler implements LanguageQuoteHandler {
  public HILQuoteHandler() {
    super(HILTokenTypes.STRING_LITERALS);
  }

  @Override
  public Language getLanguage() {
    return HILLanguage.INSTANCE;
  }
}
