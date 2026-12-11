// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.codeinsight;

import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionProvider;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.util.ProcessingContext;

public final class HclKeywordsCompletionProvider implements CompletionProvider {
  public static final HclKeywordsCompletionProvider INSTANCE = new HclKeywordsCompletionProvider();

  private HclKeywordsCompletionProvider() {
  }

  @Override
  public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
    result.addAllElements(HclKeywordsCompletionProviderKt.Keywords.stream().map(LookupElementBuilder::create).toList());
  }
}
