// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.test.codeinsight;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import consulo.language.Language;
import consulo.language.editor.completion.CompletionContributor;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.codeinsight.HclBlockPropertiesCompletionProvider;
import org.intellij.terraform.hcl.codeinsight.HclBlockTypeNameCompletionProvider;
import org.intellij.terraform.hcl.codeinsight.HclRootBlockCompletionProvider;
import org.intellij.terraform.test.patterns.TfTestPsiPatterns;

@ExtensionImpl
public class TfTestCompletionContributor extends CompletionContributor implements DumbAware {
  public TfTestCompletionContributor() {
    HclRootBlockCompletionProvider.INSTANCE.registerTo(this, TfTestPsiPatterns.TfTestFile);
    HclBlockPropertiesCompletionProvider.INSTANCE.registerTo(this, TfTestPsiPatterns.TfTestFile);

    HclBlockTypeNameCompletionProvider.INSTANCE.registerTo(this, TfTestPsiPatterns.TfTestFile);
    TfTestObjectKeyCompletionProvider.INSTANCE.registerTo(this, TfTestPsiPatterns.TfTestFile);
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
