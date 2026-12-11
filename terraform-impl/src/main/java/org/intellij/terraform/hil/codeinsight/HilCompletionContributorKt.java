// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.codeinsight;

import consulo.language.Language;
import consulo.language.pattern.PatternCondition;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.psi.PsiElement;
import consulo.language.util.ProcessingContext;

import java.util.Arrays;
import java.util.List;

public final class HilCompletionContributorKt {
  private HilCompletionContributorKt() {
  }

  public static <T extends PsiElement, Self extends PsiElementPattern<T, Self>> PsiElementPattern<T, Self> withLanguages(
    PsiElementPattern<T, Self> receiver, Language... languages) {
    List<Language> languageList = Arrays.asList(languages);
    return receiver.with(new PatternCondition<T>("withLanguages") {
      @Override
      public boolean accepts(T t, ProcessingContext context) {
        return languageList.contains(t.getLanguage());
      }
    });
  }
}
