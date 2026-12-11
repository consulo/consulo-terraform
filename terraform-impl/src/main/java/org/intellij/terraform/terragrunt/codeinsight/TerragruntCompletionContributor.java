// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.terragrunt.codeinsight;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import consulo.language.Language;
import consulo.language.editor.completion.CompletionContributor;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.codeinsight.HclBlockPropertiesCompletionProvider;
import org.intellij.terraform.hcl.codeinsight.HclRootBlockCompletionProvider;
import org.intellij.terraform.terragrunt.patterns.TerragruntPsiPatterns;

@ExtensionImpl
public class TerragruntCompletionContributor extends CompletionContributor implements DumbAware {
  public TerragruntCompletionContributor() {
    HclRootBlockCompletionProvider.INSTANCE.registerTo(this, TerragruntPsiPatterns.TerragruntFile);
    HclBlockPropertiesCompletionProvider.INSTANCE.registerTo(this, TerragruntPsiPatterns.TerragruntFile);
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
