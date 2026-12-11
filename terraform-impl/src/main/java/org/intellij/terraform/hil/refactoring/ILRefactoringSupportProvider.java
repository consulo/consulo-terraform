// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.refactoring;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.refactoring.RefactoringSupportProvider;
import consulo.language.editor.refactoring.action.RefactoringActionHandler;
import consulo.language.psi.PsiElement;
import org.intellij.terraform.hil.HILLanguage;
import org.intellij.terraform.hil.psi.ILLiteralExpression;
import org.intellij.terraform.hil.psi.ILVariable;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class ILRefactoringSupportProvider extends RefactoringSupportProvider {
  @Override
  public boolean isInplaceRenameAvailable(PsiElement element, @Nullable PsiElement context) {
    return element instanceof ILVariable || element instanceof ILLiteralExpression;
  }

  @Override
  public boolean isMemberInplaceRenameAvailable(PsiElement element, @Nullable PsiElement context) {
    return element instanceof ILVariable || element instanceof ILLiteralExpression;
  }

  @Override
  public RefactoringActionHandler getIntroduceVariableHandler() {
    return new ILIntroduceVariableHandler();
  }

  @Override
  public Language getLanguage() {
    return HILLanguage.INSTANCE;
  }
}
