// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu.codeinsight;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import consulo.language.Language;
import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.opentofu.OpenTofuConstants;
import org.intellij.terraform.opentofu.patterns.OpenTofuPatterns;

@ExtensionImpl
public class OpenTofuCompletionContributor extends CompletionContributor implements DumbAware {
  public OpenTofuCompletionContributor() {
    extend(CompletionType.BASIC, OpenTofuPatterns.EncryptionMethodKeysEmptyValue, (parameters, context, result) -> {
      result.addElement(LookupElementBuilder.create(OpenTofuConstants.TOFU_KEY_PROVIDER));
    });
    extend(CompletionType.BASIC, OpenTofuPatterns.EncryptionMethodEmptyValue, (parameters, context, result) -> {
      result.addElement(LookupElementBuilder.create(OpenTofuConstants.TOFU_ENCRYPTION_METHOD_PROPERTY));
    });
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
