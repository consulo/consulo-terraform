// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionType;
import consulo.language.pattern.ElementPattern;
import consulo.language.psi.LeafPsiElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiUtilCore;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.terraform.hil.HILElementTypes;

@ExtensionImpl
public class TftplLanguageCompletionContributor extends CompletionContributor {
  private static final ElementPattern<PsiElement> hilEmptyControlStructurePattern =
    TftplTemplateVariableSearchUtilsKt.createPattern(element ->
                                                       element instanceof LeafPsiElement
                                                       && TftplTemplateVariableSearchUtilsKt.getTemplateFileViewProvider(element) != null
                                                       && PsiUtilCore.getElementType(PsiTreeUtil.prevCodeLeaf(element)) == HILElementTypes.TEMPLATE_START
    );

  public TftplLanguageCompletionContributor() {
    extend(CompletionType.BASIC, hilEmptyControlStructurePattern, new HilTemplateAvailableSyntaxCompletionProvider());
  }

  @Override
  public Language getLanguage() {
    return Language.ANY;
  }
}
