// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.refactoring;

import consulo.annotation.access.RequiredReadAction;
import consulo.codeEditor.Editor;
import consulo.dataContext.DataContext;
import consulo.language.editor.refactoring.action.RefactoringActionHandler;
import consulo.language.editor.refactoring.util.CommonRefactoringUtil;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.annotation.RequiredUIAccess;
import org.jspecify.annotations.Nullable;

public abstract class BaseIntroduceVariableHandler<T extends PsiElement> implements RefactoringActionHandler {
  @RequiredUIAccess
  private static void showErrorMessage(Project project, @Nullable Editor editor, LocalizeValue message) {
    CommonRefactoringUtil.showErrorHint(project, editor, message, HCLLocalize.introduceVariableTitle(), "refactoring.extractMethod");
  }

  @RequiredUIAccess
  public static void showCannotPerformError(Project project, Editor editor) {
    showErrorMessage(project, editor, HCLLocalize.refactoringIntroduceSelectionError());
  }

  @Override
  @RequiredUIAccess
  public void invoke(Project project, PsiElement[] elements, DataContext dataContext) {
    throw new UnsupportedOperationException();
  }

  @Override
  @RequiredUIAccess
  public void invoke(Project project, @Nullable Editor editor, @Nullable PsiFile file, @Nullable DataContext dataContext) {
    if (editor == null || file == null || dataContext == null) return;
    PsiDocumentManager.getInstance(project).commitAllDocuments();
    performAction(createOperation(editor, file, project));
  }

  protected abstract BaseIntroduceOperation<T> createOperation(Editor editor, PsiFile file, Project project);

  public abstract void performAction(BaseIntroduceOperation<T> operation);
}
