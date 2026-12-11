// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.codeinsight;

import consulo.codeEditor.Editor;
import consulo.codeEditor.util.EditorModificationUtil;
import consulo.language.ast.ASTNode;
import consulo.language.editor.AutoPopupController;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.InsertHandler;
import consulo.language.editor.completion.lookup.InsertionContext;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import org.intellij.terraform.hil.HILElementTypes;
import org.intellij.terraform.hil.psi.ILSelectExpression;
import org.intellij.terraform.hil.psi.ILVariable;

public final class ScopeSelectInsertHandler implements InsertHandler<LookupElement> {
  public static final ScopeSelectInsertHandler INSTANCE = new ScopeSelectInsertHandler();

  private ScopeSelectInsertHandler() {
  }

  @Override
  public void handleInsert(InsertionContext context, LookupElement item) {
    Editor editor = context.getEditor();
    PsiFile file = context.getFile();

    Project project = editor.getProject();
    if (project == null || project.isDisposed()) return;

    PsiElement e = file.findElementAt(context.getStartOffset());
    if (e == null) return;

    PsiElement element;
    ASTNode node = e.getNode();
    if (node != null && node.getElementType() == HILElementTypes.ID) {
      element = e.getParent();
    }
    else {
      element = e;
    }
    if (!(element instanceof ILVariable)) return;

    PsiElement parent = element.getParent();
    if (parent instanceof ILSelectExpression) {
      // Already select expression
      return;
    }

    if (" .".indexOf(context.getCompletionChar()) >= 0) {
      context.setAddCompletionChar(false);
    }
    EditorModificationUtil.insertStringAtCaret(editor, ".");
    scheduleBasicCompletion(context);
    PsiDocumentManager.getInstance(project).commitDocument(editor.getDocument());
  }

  private static void scheduleBasicCompletion(InsertionContext context) {
    context.setLaterRunnable(() -> {
      if (context.getProject().isDisposed() || context.getEditor().isDisposed()) return;
      AutoPopupController.getInstance(context.getProject()).showCompletionPopup(context.getEditor(), CompletionType.BASIC, true, false, true);
    });
  }

}
