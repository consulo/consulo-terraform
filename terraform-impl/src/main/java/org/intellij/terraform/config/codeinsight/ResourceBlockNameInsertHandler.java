// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.codeinsight;

import consulo.codeEditor.Editor;
import consulo.language.editor.completion.lookup.InsertHandler;
import consulo.language.editor.completion.lookup.InsertionContext;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;

public class ResourceBlockNameInsertHandler implements InsertHandler<LookupElement> {
  private final BlockType type;

  public ResourceBlockNameInsertHandler(BlockType type) {
    this.type = type;
  }

  public BlockType getType() {
    return type;
  }

  @Override
  public void handleInsert(InsertionContext context, LookupElement item) {
    Editor editor = context.getEditor();
    PsiFile file = context.getFile();
    Project project = context.getProject();

    if (project.isDisposed()) return;

    PsiElement element = file.findElementAt(context.getStartOffset());
    if (element == null) return;
    PsiElement parent;

    if (element instanceof HCLIdentifier) {
      parent = element.getParent();
      if (parent == null) return;
    }
    else if (element.getNode() != null && element.getNode().getElementType() == HCLElementTypes.ID) {
      PsiElement p = element.getParent();
      if (p instanceof HCLElement) {
        parent = p instanceof HCLObject ? p : p.getParent();
        if (parent == null) return;
      }
      else {
        parent = p;
      }
    }
    else {
      return;
    }

    if (parent instanceof HCLProperty) {
      return;
    }

    Integer offset = null;
    int current;
    int expected = type.getArgs();
    boolean addBraces = false;
    if (parent instanceof HCLBlock block && TfInsertHandlerService.isNextNameOnTheSameLine(element, context.getDocument())) {
      // Count existing arguments and add missing
      HCLElement[] elements = block.getNameElements();
      current = elements.length - 1;
      // Locate caret to latest argument
      HCLElement last = elements[elements.length - 1];
      // TODO: Move caret to last argument properly
      editor.getCaretModel().moveToOffset(last.getTextRange().getEndOffset());
    }
    else {
      // Add arguments and braces
      current = 0;
      addBraces = true;
    }
    // TODO check context.completionChar before adding arguments or braces

    if (current < expected) {
      offset = editor.getCaretModel().getOffset() + 2;
      TfInsertHandlerService.addArguments(expected - current, editor);
      TfInsertHandlerService.scheduleBasicCompletion(context);
    }
    if (addBraces) {
      TfInsertHandlerService.addBraces(editor);
    }
    PsiDocumentManager.getInstance(project).commitDocument(editor.getDocument());

    if (offset != null) {
      editor.getCaretModel().moveToOffset(offset);
    }
    if (!type.getProperties().isEmpty()) {
      TfInsertHandlerService.getInstance(project).addBlockRequiredProperties(file, editor, project);
    }
  }
}
