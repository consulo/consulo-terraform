// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.codeinsight;

import consulo.codeEditor.Editor;
import consulo.codeEditor.util.EditorModificationUtil;
import consulo.document.Document;
import consulo.language.editor.completion.lookup.InsertHandler;
import consulo.language.editor.completion.lookup.InsertionContext;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import java.util.Objects;

public final class QuoteInsertHandler implements InsertHandler<LookupElement> {
  public static final QuoteInsertHandler INSTANCE = new QuoteInsertHandler();

  private QuoteInsertHandler() {
  }

  @Override
  public void handleInsert(InsertionContext context, LookupElement item) {
    Editor editor = context.getEditor();
    PsiFile file = context.getFile();
    PsiElement element = file.findElementAt(context.getStartOffset());
    Character c = null;
    if (element instanceof HCLStringLiteral) {
      var type = Objects.requireNonNull(element.getNode().getFirstChildNode()).getElementType();
      if (type == HCLElementTypes.SINGLE_QUOTED_STRING) c = '\'';
      else if (type == HCLElementTypes.DOUBLE_QUOTED_STRING) c = '\"';
    }
    else {
      var type = element != null && element.getNode() != null ? element.getNode().getElementType() : null;
      if (type == HCLElementTypes.SINGLE_QUOTED_STRING) c = '\'';
      else if (type == HCLElementTypes.DOUBLE_QUOTED_STRING) c = '\"';
    }
    if (c == null) return;
    if (context.getCompletionChar() == c) return;
    Project project = editor.getProject();
    if (project == null || project.isDisposed()) return;

    if (!isCharAtCaret(editor, c)) {
      EditorModificationUtil.insertStringAtCaret(editor, String.valueOf(c));
      PsiDocumentManager.getInstance(project).commitDocument(editor.getDocument());
    }
    else {
      editor.getCaretModel().moveToOffset(editor.getCaretModel().getOffset() + 1);
    }
  }

  private static boolean isCharAtCaret(Editor editor, char c) {
    int startOffset = editor.getCaretModel().getOffset();
    Document document = editor.getDocument();
    return document.getTextLength() > startOffset && document.getCharsSequence().charAt(startOffset) == c;
  }
}
