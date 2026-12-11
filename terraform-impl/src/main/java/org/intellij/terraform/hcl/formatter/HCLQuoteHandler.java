// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.formatter;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.action.LanguageQuoteHandler;
import consulo.language.editor.action.SimpleTokenSetQuoteHandler;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.HCLTokenTypes;

@ExtensionImpl
public class HCLQuoteHandler extends SimpleTokenSetQuoteHandler implements LanguageQuoteHandler {
  public HCLQuoteHandler() {
    super(HCLTokenTypes.STRING_LITERALS);
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
