// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.stack.component;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import consulo.language.Language;
import consulo.language.editor.completion.CompletionContributor;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.codeinsight.HclBlockPropertiesCompletionProvider;
import org.intellij.terraform.hcl.codeinsight.HclBlockTypeNameCompletionProvider;
import org.intellij.terraform.hcl.codeinsight.HclRequiredProvidersCompletion;
import org.intellij.terraform.hcl.codeinsight.HclRootBlockCompletionProvider;

@ExtensionImpl
public class TfComponentCompletionContributor extends CompletionContributor implements DumbAware {
  public TfComponentCompletionContributor() {
    HclRootBlockCompletionProvider.INSTANCE.registerTo(this, TfComponentPsiPatterns.TfComponentFile);
    HclBlockPropertiesCompletionProvider.INSTANCE.registerTo(this, TfComponentPsiPatterns.TfComponentFile);

    HclRequiredProvidersCompletion.INSTANCE.registerTo(this, TfComponentPsiPatterns.TfComponentRequiredProviders);

    HclBlockTypeNameCompletionProvider.INSTANCE.registerTo(this, TfComponentPsiPatterns.TfComponentFile);

    TfComponentObjectKeyCompletionProvider.INSTANCE.registerTo(this, TfComponentPsiPatterns.TfComponentFile);
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
