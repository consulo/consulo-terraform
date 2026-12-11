// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.test.codeinsight;

import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.psi.PsiElement;
import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.config.model.TfFunction;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hil.codeinsight.HilExpressionCompletionProvider;
import org.intellij.terraform.hil.patterns.HILPatterns;
import org.intellij.terraform.test.patterns.TfTestPsiPatterns;

public final class TfTestExpressionCompletionProvider extends HilExpressionCompletionProvider {
  public static final TfTestExpressionCompletionProvider INSTANCE = new TfTestExpressionCompletionProvider();

  private final PsiElementPattern.Capture<PsiElement> expressionPosition = HILPatterns.getExpressionPattern(
    PlatformPatterns.psiElement(HCLElement.class)
      .inFile(TfTestPsiPatterns.TfTestFile)
  );

  private TfTestExpressionCompletionProvider() {
  }

  @Override
  public PsiElementPattern.Capture<PsiElement> getExpressionPosition() {
    return expressionPosition;
  }

  @Override
  public void addAdditionalCompletions(PsiElement expression, CompletionResultSet result) {
    TfTypeModel model = TypeModelProvider.getModel(expression);
    for (TfFunction function : model.getProviderDefinedFunctions()) {
      result.addElement(TfCompletionUtil.createFunction(function));
    }
  }
}
