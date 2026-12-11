// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import com.intellij.terraform.template.model.TemplateFuncVariableCollectorKt;
import com.intellij.terraform.template.model.TftplVariable;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.language.editor.navigation.GotoDeclarationHandler;
import consulo.language.pattern.ElementPattern;
import consulo.language.psi.PsiElement;
import org.intellij.terraform.TemporaryProgressIndicatorReincarnationUtilsKt;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@ExtensionImpl
public class TftplVariableGoToDeclarationHandler implements GotoDeclarationHandler {
  private static final ElementPattern<PsiElement> injectedVariablePattern =
    TftplTemplateVariableSearchUtilsKt.createHilVariablePattern(TftplTemplateVariableSearchUtilsKt::isInjectedHil);

  @Override
  @RequiredReadAction
  public @Nullable PsiElement[] getGotoDeclarationTargets(@Nullable PsiElement sourceElement, int offset, Editor editor) {
    PsiElement effectiveVariableToSearch;
    if (sourceElement == null) {
      return PsiElement.EMPTY_ARRAY;
    }
    else if (isTftplVariable(sourceElement)) {
      effectiveVariableToSearch = sourceElement;
    }
    else if (isInjectedVariable(sourceElement)) {
      effectiveVariableToSearch = TftplTemplateVariableSearchUtilsKt.translateToTemplateLanguageElement(sourceElement);
    }
    else {
      return PsiElement.EMPTY_ARRAY;
    }

    return tryResolveVariable(effectiveVariableToSearch).toArray(PsiElement.EMPTY_ARRAY);
  }

  private static boolean isTftplVariable(@Nullable PsiElement psiElement) {
    return psiElement != null && TftplTemplateVariableSearchUtilsKt.hilVariablePattern.accepts(psiElement);
  }

  private static boolean isInjectedVariable(@Nullable PsiElement psiElement) {
    return psiElement != null && injectedVariablePattern.accepts(psiElement);
  }

  @RequiredReadAction
  private static List<PsiElement> tryResolveVariable(@Nullable PsiElement sourceElement) {
    if (sourceElement == null) return List.of();
    String searchedVariableName = sourceElement.getText();
    if (searchedVariableName == null || searchedVariableName.isBlank()) return List.of();
    return TemporaryProgressIndicatorReincarnationUtilsKt.withGuaranteedProgressIndicator(() -> {
      List<PsiElement> result = new ArrayList<>();
      for (TftplVariable variable : TemplateFuncVariableCollectorKt.collectAvailableVariables(sourceElement)) {
        if (variable.getName().equals(searchedVariableName)) {
          result.add(variable.getNavigationElement());
        }
      }
      return result;
    });
  }
}
