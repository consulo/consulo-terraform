// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.findUsages;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.cacheBuilder.WordsScanner;
import org.intellij.terraform.config.TerraformLanguage;
import org.intellij.terraform.config.TfParserDefinition;
import org.intellij.terraform.hcl.findUsages.HCLFindUsagesProvider;
import org.intellij.terraform.hcl.findUsages.HCLWordsScanner;

@ExtensionImpl
public class TfFindUsagesProvider extends HCLFindUsagesProvider {
  @Override
  public WordsScanner getWordsScanner() {
    return new HCLWordsScanner(TfParserDefinition.createLexer());
  }

  @Override
  public Language getLanguage() {
    return TerraformLanguage.INSTANCE;
  }
}
