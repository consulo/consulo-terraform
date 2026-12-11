// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import com.intellij.terraform.template.model.TemplateFuncVariableCollectorKt;
import com.intellij.terraform.template.model.TftplVariable;
import consulo.annotation.access.RequiredReadAction;
import consulo.application.progress.ProgressManager;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionProvider;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.PrioritizedLookupElement;
import consulo.language.psi.PsiElement;
import consulo.language.util.ProcessingContext;

class TftplVariableCompletionProvider implements CompletionProvider {
  @Override
  @RequiredReadAction
  public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
    PsiElement effectivePosition = TftplTemplateVariableSearchUtilsKt.translateToTemplateLanguageElement(parameters.getPosition());
    if (effectivePosition == null) return;
    for (TftplVariable variable : TemplateFuncVariableCollectorKt.collectAvailableVariables(effectivePosition)) {
      ProgressManager.checkCanceled();
      // avoid prefix-matching because the preceding text is treated like an outer language element
      result.withPrefixMatcher("").addElement(createVariableLookup(variable));
    }
  }

  private static LookupElement createVariableLookup(TftplVariable variable) {
    return PrioritizedLookupElement.withPriority(
      TftplTemplateVariableSearchUtilsKt.createVariableLookupSkeleton(variable)
        .withInsertHandler((context, item) -> {
          context.getDocument().replaceString(context.getStartOffset(), context.getTailOffset(), escapeLookup(item.getLookupString()));
        }),
      TftplTemplateVariableSearchUtilsKt.HIGH_COMPLETION_PRIORITY);
  }

  private static String escapeLookup(String lookupText) {
    return "${" + lookupText + "}";
  }
}
