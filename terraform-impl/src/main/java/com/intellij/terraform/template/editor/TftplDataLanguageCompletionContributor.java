// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.ast.IElementType;
import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionType;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.pattern.PatternCondition;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiUtilCore;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hil.HILElementType;
import org.intellij.terraform.hil.HILTokenType;
import org.jspecify.annotations.Nullable;
import java.util.Objects;

@ExtensionImpl
public class TftplDataLanguageCompletionContributor extends CompletionContributor {
  private static final PsiElementPattern.Capture<PsiElement> unparsedSegmentPattern = PlatformPatterns.psiElement()
    .with(
      new PatternCondition<PsiElement>("isHclTemplateDataLanguageButNotInjection") {
        @Override
        public boolean accepts(PsiElement element, @Nullable ProcessingContext context) {
          IElementType elementType = PsiUtilCore.getElementType(element);
          return !(elementType instanceof HILElementType)
                 && !(elementType instanceof HILTokenType)
                 && TftplTemplateVariableSearchUtilsKt.getTemplateFileViewProvider(element) != null
                 && (elementType != HCLElementTypes.DOUBLE_QUOTED_STRING
                     || !InjectedLanguageManager.getInstance(element.getProject()).isInjectedFragment(Objects.requireNonNull(element.getContainingFile())));
        }
      }
    );

  public TftplDataLanguageCompletionContributor() {
    extend(CompletionType.BASIC, unparsedSegmentPattern, new TftplVariableCompletionProvider());
  }

  @Override
  public Language getLanguage() {
    return Language.ANY;
  }
}
