// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.stack.deployment;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import consulo.language.Language;
import consulo.language.editor.completion.CompletionContributor;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.codeinsight.HclBlockPropertiesCompletionProvider;
import org.intellij.terraform.hcl.codeinsight.HclRootBlockCompletionProvider;

@ExtensionImpl
public class TfDeployCompletionContributor extends CompletionContributor implements DumbAware {
  public TfDeployCompletionContributor() {
    HclRootBlockCompletionProvider.INSTANCE.registerTo(this, TfDeployCompletionContributorKt.TfDeployFile);
    HclBlockPropertiesCompletionProvider.INSTANCE.registerTo(this, TfDeployCompletionContributorKt.TfDeployFile);
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
