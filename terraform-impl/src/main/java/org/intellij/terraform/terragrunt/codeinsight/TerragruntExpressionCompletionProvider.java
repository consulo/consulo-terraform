// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.terragrunt.codeinsight;

import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.config.model.TfFunction;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hil.codeinsight.HilExpressionCompletionProvider;
import org.intellij.terraform.hil.patterns.HILPatterns;
import org.intellij.terraform.terragrunt.UtilKt;
import org.intellij.terraform.terragrunt.model.TerragruntFunctionsKt;
import org.intellij.terraform.terragrunt.patterns.TerragruntPsiPatterns;

import java.util.Set;

public final class TerragruntExpressionCompletionProvider extends HilExpressionCompletionProvider {
  public static final TerragruntExpressionCompletionProvider INSTANCE = new TerragruntExpressionCompletionProvider();

  private final PsiElementPattern.Capture<PsiElement> expressionPosition = HILPatterns.getExpressionPattern(
    PlatformPatterns.psiElement(HCLElement.class)
      .inFile(TerragruntPsiPatterns.TerragruntFile)
  );

  private TerragruntExpressionCompletionProvider() {
  }

  @Override
  public PsiElementPattern.Capture<PsiElement> getExpressionPosition() {
    return expressionPosition;
  }

  @Override
  public void addAdditionalCompletions(PsiElement expression, CompletionResultSet result) {
    addTerragruntFunctions(result);
    addScopeCompletions(expression, result);
  }

  private void addTerragruntFunctions(CompletionResultSet result) {
    for (TfFunction function : TerragruntFunctionsKt.TerragruntFunctions) {
      result.addElement(TfCompletionUtil.createFunction(function, true));
    }
  }

  private void addScopeCompletions(PsiElement expression, CompletionResultSet result) {
    PsiFile topLevelFile = InjectedLanguageManager.getInstance(expression.getProject()).getTopLevelFile(expression);
    if (topLevelFile == null) return;
    Set<String> scopes = UtilKt.isTerragruntStack(topLevelFile)
                         ? TerragruntUnitHelper.StackScope
                         : TerragruntUnitHelper.TerragruntScope;
    for (String scope : scopes) {
      result.addElement(TfCompletionUtil.createScopeLookup(scope));
    }
  }
}
