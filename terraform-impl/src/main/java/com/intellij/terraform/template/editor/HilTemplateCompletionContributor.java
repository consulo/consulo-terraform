// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionType;
import org.intellij.terraform.hil.HILLanguage;

@ExtensionImpl
public class HilTemplateCompletionContributor extends CompletionContributor {
  public HilTemplateCompletionContributor() {
    extend(CompletionType.BASIC, TftplTemplateVariableSearchUtilsKt.hilVariablePattern, new HilTemplateVariableCompletionProvider());
  }

  @Override
  public Language getLanguage() {
    return HILLanguage.INSTANCE;
  }
}
