// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.codeinsight;

import consulo.codeEditor.Editor;
import consulo.codeEditor.util.EditorModificationUtil;
import consulo.language.ast.ASTNode;
import consulo.language.editor.AutoPopupController;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionProvider;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.InsertHandler;
import consulo.language.editor.completion.lookup.InsertionContext;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import consulo.project.Project;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLMethodCallExpression;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.common.MethodCallExpression;
import org.intellij.terraform.hcl.psi.common.SelectExpression;

import java.util.List;

public final class VariableTypeCompletionProvider implements CompletionProvider {
  public static final VariableTypeCompletionProvider INSTANCE = new VariableTypeCompletionProvider();

  private VariableTypeCompletionProvider() {
  }

  @Override
  public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
    PsiElement position = parameters.getPosition(); // AST element
    if (!(position.getParent() instanceof HCLIdentifier parent)) return;

    HCLProperty p = PsiTreeUtil.getTopmostParentOfType(parent, HCLProperty.class);
    if (p == null) return;
    if (!PsiTreeUtil.isAncestor(p.getValue(), parent, false)) return;
    HCLMethodCallExpression call;
    call = PsiTreeUtil.getParentOfType(parent, HCLMethodCallExpression.class, true);
    if (call != null && call.getCallee() == parent) {
      call = PsiTreeUtil.getParentOfType(parent.getParent(), HCLMethodCallExpression.class, true);
    }
    switch (p.getName()) {
      case "type" -> {
        for (String it : List.of("string", "number", "bool", "any")) {
          result.addElement(LookupElementBuilder.create(it));
        }
        for (String it : List.of("list", "set", "map", "object", "tuple")) {
          result.addElement(LookupElementBuilder.create(it).withInsertHandler(FunctionInsertHandler.INSTANCE));
        }
        if (call != null && "object".equals(call.getCallee().getText())) {
          // Keyword "optional" is valid only as a modifier for object type attributes.
          result.addElement(LookupElementBuilder.create("optional").withInsertHandler(FunctionInsertHandler.INSTANCE));
        }
      }
      case "default" -> {

      }
      default -> {
      }
    }
  }


  public static final class FunctionInsertHandler implements InsertHandler<LookupElement> {
    public static final FunctionInsertHandler INSTANCE = new FunctionInsertHandler();

    private FunctionInsertHandler() {
    }

    @Override
    public void handleInsert(InsertionContext context, LookupElement item) {
      Editor editor = context.getEditor();
      PsiFile file = context.getFile();

      Project project = editor.getProject();
      if (project == null || project.isDisposed()) return;

      PsiElement e = file.findElementAt(context.getStartOffset());
      if (e == null) return;

      ASTNode node = e.getNode();
      PsiElement candidate = node != null && node.getElementType() == HCLElementTypes.ID ? e.getParent() : e;
      if (!(candidate instanceof HCLIdentifier element)) return;

      String name = item.getLookupString();

      // Probably first element in interpolation OR under ILSelectExpression
      PsiElement parent = element.getParent();
      if (parent instanceof SelectExpression<?>) {
        return;
      }

      if (" (".indexOf(context.getCompletionChar()) >= 0) {
        context.setAddCompletionChar(false);
      }

      if (parent instanceof MethodCallExpression<?>) {
        // Looks like function name was modified
      }
      else {
        String addText;
        int addShift;
        switch (name) {
          case "object" -> {
            addText = "({})";
            addShift = 2;
          }
          case "tuple" -> {
            addText = "([])";
            addShift = 2;
          }
          default -> {
            addText = "()";
            addShift = 1;
          }
        }
        EditorModificationUtil.insertStringAtCaret(editor, addText, false, false);
        editor.getCaretModel().moveToOffset(editor.getCaretModel().getOffset() + addShift);
        scheduleBasicCompletion(context);
      }

      PsiDocumentManager.getInstance(project).commitDocument(editor.getDocument());
    }


    private static void scheduleBasicCompletion(InsertionContext context) {
      context.setLaterRunnable(() -> {
        if (context.getProject().isDisposed() || context.getEditor().isDisposed()) return;
        AutoPopupController.getInstance(context.getProject()).showCompletionPopup(context.getEditor(), CompletionType.BASIC, true, false, true);
      });
    }
  }

}
