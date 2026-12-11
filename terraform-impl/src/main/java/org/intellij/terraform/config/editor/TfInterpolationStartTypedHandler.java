// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.editor;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.document.Document;
import consulo.document.util.TextRange;
import consulo.language.ast.ASTNode;
import consulo.language.editor.CodeInsightSettings;
import consulo.language.editor.action.TypedHandlerDelegate;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.psi.HCLFile;

// Handles autoinsert '}' after '${' in string literals (Issue https://github.com/VladRassokhin/intellij-hcl/issues/63)
@ExtensionImpl
public class TfInterpolationStartTypedHandler extends TypedHandlerDelegate {
  @Override
  @RequiredReadAction
  public Result charTyped(char c, Project project, Editor editor, PsiFile file) {
    if (c != '{') return Result.CONTINUE;

    if (!(file instanceof HCLFile hclFile) || !hclFile.isInterpolationsAllowed()) return Result.CONTINUE;

    if (!CodeInsightSettings.getInstance().AUTOINSERT_PAIR_BRACKET) return Result.CONTINUE;

    Document document = editor.getDocument();
    PsiDocumentManager.getInstance(project).commitDocument(document);

    int offset = editor.getCaretModel().getOffset();
    PsiElement element = file.findElementAt(offset);
    ASTNode node = element != null ? element.getNode() : null;

    if (node != null && HCLTokenTypes.STRING_LITERALS.contains(node.getElementType())
        && "$".equals(document.getText(TextRange.from(offset - 2, 1)))
        && (offset >= document.getTextLength() || !"}".equals(document.getText(TextRange.from(offset, 1))))) {
      document.insertString(offset, "}");
      return Result.STOP;
    }

    return Result.CONTINUE;
  }
}
