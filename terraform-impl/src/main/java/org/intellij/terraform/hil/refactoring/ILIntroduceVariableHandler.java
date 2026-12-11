// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.refactoring;

import consulo.application.Application;
import consulo.codeEditor.CaretModel;
import consulo.codeEditor.Editor;
import consulo.codeEditor.SelectionModel;
import consulo.document.Document;
import consulo.language.editor.CodeInsightUtilCore;
import consulo.language.editor.WriteCommandAction;
import consulo.language.editor.refactoring.event.RefactoringEventData;
import consulo.language.editor.refactoring.event.RefactoringEventListener;
import consulo.language.editor.refactoring.introduce.IntroduceTargetChooser;
import consulo.language.editor.refactoring.introduce.inplace.OccurrencesChooser;
import consulo.language.editor.refactoring.localize.RefactoringLocalize;
import consulo.language.editor.refactoring.util.CommonRefactoringUtil;
import consulo.language.editor.template.TemplateManager;
import consulo.language.editor.template.TemplateState;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiUtilCore;
import consulo.language.psi.PsiWhiteSpace;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.config.psi.TfElementGenerator;
import org.intellij.terraform.config.refactoring.BaseIntroduceOperation;
import org.intellij.terraform.config.refactoring.BaseIntroduceVariableHandler;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hil.psi.ILElementGenerator;
import org.intellij.terraform.hil.psi.ILExpression;
import org.intellij.terraform.hil.psi.ILExpressionHolder;
import org.intellij.terraform.hil.psi.ILLiteralExpression;
import org.intellij.terraform.hil.psi.ILMethodCallExpression;
import org.intellij.terraform.hil.psi.ILParameterList;
import org.intellij.terraform.hil.psi.ILParenthesizedExpression;
import org.intellij.terraform.hil.psi.ILPsiFile;
import org.intellij.terraform.hil.psi.ILSelectExpression;
import org.intellij.terraform.hil.psi.ILVariable;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

public class ILIntroduceVariableHandler extends BaseIntroduceVariableHandler<ILExpression> {
  public static final String REFACTORING_ID = "hil.refactoring.extractVariable";

  public static @Nullable PsiElement findOccurrenceUnderCaret(List<PsiElement> occurrences, Editor editor) {
    if (occurrences.isEmpty()) {
      return null;
    }
    int offset = editor.getCaretModel().getOffset();
    for (PsiElement it : occurrences) {
      if (it.getTextRange().contains(offset)) return it;
    }
    int line = editor.getDocument().getLineNumber(offset);
    for (PsiElement occurrence : occurrences) {
      PsiUtilCore.ensureValid(occurrence);
      if (occurrence.isValid() && editor.getDocument().getLineNumber(occurrence.getTextRange().getStartOffset()) == line) {
        return occurrence;
      }
    }
    for (PsiElement occurrence : occurrences) {
      PsiUtilCore.ensureValid(occurrence);
      return occurrence;
    }
    return null;
  }

  public static @Nullable PsiElement findAnchor(PsiElement occurrence) {
    return findAnchor(List.of(occurrence));
  }

  public static @Nullable PsiElement findAnchor(List<? extends PsiElement> occurrences) {

    List<PsiElement> hosts = new ArrayList<>();
    for (PsiElement it : occurrences) {
      PsiElement host = it instanceof BaseExpression expression ? ILExpressionBaseKt.getHCLHost(expression) : it;
      if (host != null) hosts.add(host);
    }

    if (hosts.isEmpty()) return null;

    int minOffset = Integer.MAX_VALUE;
    for (PsiElement it : hosts) {
      minOffset = Math.min(minOffset, it.getTextRange().getStartOffset());
    }

    PsiFile statements = null;
    for (PsiElement it : hosts) {
      PsiFile file = it.getContainingFile();
      if (file != null) {
        statements = file;
        break;
      }
    }
    if (statements == null) return null;

    PsiElement child = null;
    for (PsiElement aChildren : statements.getChildren()) {
      child = aChildren;
      if (child.getTextRange().contains(minOffset)) {
        break;
      }
    }

    return child;
  }

  @Override
  protected IntroduceOperation createOperation(Editor editor, PsiFile file, Project project) {
    return new IntroduceOperation(project, editor, file, null);
  }

  @Override
  public void performAction(BaseIntroduceOperation<ILExpression> baseOperation) {
    if (!(baseOperation instanceof IntroduceOperation operation)) return;
    PsiFile file = operation.getFile();
    if (!CommonRefactoringUtil.checkReadOnlyStatus(file)) {
      return;
    }
    Editor editor = operation.getEditor();
    if (editor.getSettings().isVariableInplaceRenameEnabled()) {
      TemplateState templateState = TemplateManager.getInstance(operation.getProject()).getTemplateState(operation.getEditor());
      if (templateState != null && !templateState.isFinished()) {
        return;
      }
    }

    PsiElement element1 = null;
    PsiElement element2 = null;
    SelectionModel selectionModel = editor.getSelectionModel();
    if (selectionModel.hasSelection()) {
      element1 = file.findElementAt(selectionModel.getSelectionStart());
      element2 = file.findElementAt(selectionModel.getSelectionEnd() - 1);
      if (element1 instanceof PsiWhiteSpace) {
        int startOffset = element1.getTextRange().getEndOffset();
        element1 = file.findElementAt(startOffset);
      }
      if (element2 instanceof PsiWhiteSpace) {
        int endOffset = element2.getTextRange().getStartOffset();
        element2 = file.findElementAt(endOffset - 1);
      }
    }
    else {
      if (smartIntroduce(operation)) {
        return;
      }
      CaretModel caretModel = editor.getCaretModel();
      Document document = editor.getDocument();
      int lineNumber = document.getLineNumber(caretModel.getOffset());
      if (lineNumber >= 0 && lineNumber < document.getLineCount()) {
        element1 = file.findElementAt(document.getLineStartOffset(lineNumber));
        element2 = file.findElementAt(document.getLineEndOffset(lineNumber) - 1);
      }
    }
    Project project = operation.getProject();
    if (element1 == null || element2 == null) {
      showCannotPerformError(project, editor);
      return;
    }

    element1 = ILRefactoringUtil.getSelectedExpression(element1, element2);
    if (element1 == null || !isValidIntroduceVariant(element1)) {
      showCannotPerformError(project, editor);
      return;
    }

    if (!checkIntroduceContext(file, editor, element1)) {
      return;
    }
    operation.setElement(element1);
    performActionOnElement(operation);
  }


  private boolean smartIntroduce(IntroduceOperation operation) {
    Editor editor = operation.getEditor();
    PsiFile file = operation.getFile();
    int offset = editor.getCaretModel().getOffset();
    PsiElement elementAtCaret = file.findElementAt(offset);
    if ((elementAtCaret instanceof PsiWhiteSpace && offset == elementAtCaret.getTextOffset() || elementAtCaret == null) && offset > 0) {
      elementAtCaret = file.findElementAt(offset - 1);
    }
    if (!checkIntroduceContext(file, editor, elementAtCaret)) return true;
    List<ILExpression> expressions = new ArrayList<>();
    while (elementAtCaret != null) {
      if (elementAtCaret instanceof ILExpressionHolder || elementAtCaret instanceof ILPsiFile) {
        break;
      }
      if (elementAtCaret instanceof ILExpression expression && isValidIntroduceVariant(elementAtCaret)) {
        expressions.add(expression);
      }
      elementAtCaret = elementAtCaret.getParent();
    }
    if (expressions.size() == 1 || Application.get().isUnitTestMode()) {
      operation.setElement(expressions.get(0));
      performActionOnElement(operation);
      return true;
    }
    else if (expressions.size() > 1) {
      IntroduceTargetChooser.showChooser(editor, expressions, expression -> {
        operation.setElement(expression);
        performActionOnElement(operation);
      }, PsiElement::getText);
      return true;
    }
    return false;
  }


  private boolean checkIntroduceContext(PsiFile file, Editor editor, @Nullable PsiElement element) {
    if (!isValidIntroduceContext(element)) {
      showCannotPerformError(file.getProject(), editor);
      return false;
    }
    return true;
  }

  private boolean isValidIntroduceContext(@Nullable PsiElement element) {
    // TODO: Investigate cases when refactoring should not be supported
    return element != null;
  }

  private boolean isValidIntroduceVariant(PsiElement element) {
    if (element.getParent() instanceof ILMethodCallExpression call && call.getCallee() == element) {
      return false;
    }
    if (element instanceof ILParameterList) return false;
    return element instanceof ILLiteralExpression;
  }

  private void performActionOnElement(IntroduceOperation operation) {
    PsiElement element = operation.getElement();
    ILExpression initializer = (ILExpression)element;
    operation.setInitializer(initializer);

    if (initializer != null) {
      operation.setOccurrences(getOccurrences(element, initializer));
      operation.setSuggestedNames(getSuggestedNames(initializer));
    }
    if (operation.getOccurrences().isEmpty()) {
      operation.setReplaceAll(false);
    }

    performActionOnElementOccurrences(operation);
  }

  private void performActionOnElementOccurrences(IntroduceOperation operation) {
    Editor editor = operation.getEditor();
    if (editor.getSettings().isVariableInplaceRenameEnabled()) {
      ensureName(operation);
      if (operation.isReplaceAll()) {
        performInplaceIntroduce(operation);
      }
      else {
        OccurrencesChooser.<PsiElement>simpleChooser(editor).showChooser(
          Objects.requireNonNull(operation.getElement()), operation.getOccurrences(), replaceChoice -> {
            operation.setReplaceAll(replaceChoice == OccurrencesChooser.ReplaceChoice.ALL);
            performInplaceIntroduce(operation);
          });
      }
    }
    else {
      performIntroduceWithDialog(operation);
    }
  }


  protected void performInplaceIntroduce(IntroduceOperation operation) {
    PsiElement statement = performRefactoring(operation);
    if (statement instanceof HCLBlock block) {
      PsiElement target = Objects.requireNonNull(block.getNameIdentifier());
      List<PsiElement> occurrences = operation.getOccurrences();
      PsiElement occurrence = findOccurrenceUnderCaret(occurrences, operation.getEditor());
      PsiElement elementForCaret = occurrence != null ? occurrence : target;
      if (elementForCaret instanceof ILSelectExpression select) {
        elementForCaret = (ILVariable)Objects.requireNonNull(select.getField());
      }
      operation.getEditor().getCaretModel().moveToOffset(elementForCaret.getTextRange().getStartOffset());
      // TODO: Uncomment once have idea hw to change name of variable from it's usage
//      val introducer: InplaceVariableIntroducer<PsiElement> = object : InplaceVariableIntroducer<PsiElement>(target as HCLStringLiteralMixin, operation.editor, operation.project, "Introduce Variable", operation.occurrences.toTypedArray(), null) {
//        override fun checkLocalScope(): PsiElement? {
//          return target.containingFile
//        }
//      }
//      introducer.performInplaceRefactoring(LinkedHashSet(operation.suggestedNames))
    }
  }

  private void performIntroduceWithDialog(IntroduceOperation operation) {
    Project project = operation.getProject();
    if (operation.getName() == null) {
      ILIntroduceDialog dialog = new ILIntroduceDialog(project, HCLLocalize.hilIntroduceVariableHandlerDialogCaption().get(), validator, operation);
      if (!dialog.showAndGet()) {
        return;
      }
      operation.setName(dialog.getName());
      operation.setReplaceAll(dialog.doReplaceAllOccurrences());
      // TODO: Support introducing in separate file
      //operation.setInitPlace(dialog.getInitPlace())
    }

    PsiElement declaration = performRefactoring(operation);
    if (declaration == null) return;
    Editor editor = operation.getEditor();
    editor.getCaretModel().moveToOffset(declaration.getTextRange().getEndOffset());
    editor.getSelectionModel().removeSelection();
  }


  private @Nullable PsiElement performRefactoring(IntroduceOperation operation) {
    PsiElement declaration = createDeclaration(operation);
    if (declaration == null) {
      showCannotPerformError(operation.getProject(), operation.getEditor());
      return null;
    }

    declaration = performReplace(declaration, operation);
    declaration = declaration != null ? CodeInsightUtilCore.forcePsiPostprocessAndRestoreElement(declaration) : null;
    return declaration;
  }

  private @Nullable PsiElement createDeclaration(IntroduceOperation operation) {
    ILExpression expr = operation.getInitializer();
    if (expr == null) return null;
    String name = operation.getName();
    if (name == null) return null;
    HclType exprType = ExtensionsKt.getType(expr);
    HclType type = exprType != null ? exprType : Types.String;
    return new TfElementGenerator(operation.getProject()).createVariable(name, type, expr);
  }


  private @Nullable PsiElement performReplace(PsiElement declaration,
                                              IntroduceOperation operation) {
    ILExpression expression = Objects.requireNonNull(operation.getInitializer());
    Project project = operation.getProject();
    HCLElement host = ILExpressionBaseKt.getHCLHost(expression);
    PsiFile file = host != null ? host.getContainingFile() : expression.getContainingFile();
    return WriteCommandAction.writeCommandAction(file).compute(() -> {
      try {
        RefactoringEventData afterData = new RefactoringEventData();
        afterData.addElement(declaration);
        project.getMessageBus().syncPublisher(RefactoringEventListener.class)
          .refactoringStarted(REFACTORING_ID, afterData);

        PsiElement result = addDeclaration(operation, declaration);

        PsiElement newExpression = createExpression(project, Objects.requireNonNull(operation.getName()));

        if (operation.isReplaceAll()) {
          List<PsiElement> replaced = new ArrayList<>();
          for (PsiElement it : operation.getOccurrences()) {
            replaced.add(replaceExpression(it, newExpression));
          }
          operation.setOccurrences(replaced);
        }
        else {
          PsiElement replaced = replaceExpression(expression, newExpression);
          operation.setOccurrences(List.of(replaced));
        }

        return result;
      }
      finally {
        RefactoringEventData afterData = new RefactoringEventData();
        afterData.addElement(declaration);
        project.getMessageBus().syncPublisher(RefactoringEventListener.class)
          .refactoringDone(REFACTORING_ID, afterData);
      }
    });
  }

  private PsiElement createExpression(Project project, String name) {
    return new ILElementGenerator(project).createVarReference(name);
  }

  private PsiElement replaceExpression(PsiElement expression, PsiElement newExpression) {
    return outermostParenthesizedILExpression(expression).replace(newExpression);
  }

  private @Nullable PsiElement addDeclaration(IntroduceOperation operation, PsiElement declaration) {
    PsiElement anchor = operation.isReplaceAll()
                        ? findAnchor(operation.getOccurrences())
                        : findAnchor(Objects.requireNonNull(operation.getInitializer()));
    if (anchor == null) {
      CommonRefactoringUtil.showErrorHint(
        operation.getProject(),
        operation.getEditor(),
        RefactoringLocalize.cannotPerformRefactoringWithReason(HCLLocalize.refactoringIntroduceAnchorError()),
        HCLLocalize.refactoringIntroduceError(), null
      );
      return null;
    }
    return Objects.requireNonNull(anchor.getParent()).addBefore(declaration, anchor);
  }


  private List<PsiElement> getOccurrences(@Nullable PsiElement element, ILExpression expression) {
    PsiElement context = PsiTreeUtil.getParentOfType(element, ILExpressionHolder.class, true);
    if (context == null) context = element;
    if (context == null) {
      context = expression.getContainingFile();
    }
    return ILRefactoringUtil.getOccurrences(expression, context);
  }

  private final IntroduceValidator validator = new IntroduceValidator();

  public IntroduceValidator getValidator() {
    return validator;
  }

  private Collection<String> getSuggestedNames(ILExpression expression) {
    Collection<String> candidates = generateSuggestedNames(expression);

    List<String> res = new ArrayList<>();
    for (String it : candidates) {
      if (validator.checkPossibleName(it, expression)) res.add(it);
    }

    if (res.isEmpty()) {  // no available names found, generate disambiguated suggestions
      for (String name : candidates) {
        int index = 1;
        while (!validator.checkPossibleName(name + index, expression)) {
          index++;
        }
        res.add(name + index);
      }
    }
    if (res.isEmpty()) {
      res.add("a");
    }
    return res;
  }

  private void ensureName(IntroduceOperation operation) {
    if (operation.getName() == null) {
      Collection<String> suggestedNames = operation.getSuggestedNames();
      if (suggestedNames != null && !suggestedNames.isEmpty()) {
        operation.setName(suggestedNames.iterator().next());
      }
      else {
        operation.setName("x");
      }
    }
  }

  private Collection<String> generateSuggestedNames(ILExpression expression) {
    LinkedHashSet<String> candidates = new LinkedHashSet<>();
    String text = expression.getText();
    if (expression instanceof ILMethodCallExpression call) {
      text = call.getCallee().getText();
    } // TODO: Add candidates based on HCLBlock property name
    if (text != null) {
      candidates.addAll(ILRefactoringUtil.generateNames(text));
    }
    HclType type = ExtensionsKt.getType(expression);
    if (type != null) {
      candidates.addAll(ILRefactoringUtil.generateNamesByType(type.getPresentableText()));
    }
    ILParameterList list = PsiTreeUtil.getParentOfType(expression, ILParameterList.class);
    if (list != null) {
      ILMethodCallExpression call = (ILMethodCallExpression)list.getParent();
      // TODO: resolve called method name and all known argument names
      candidates.add("arg");
    }
    return candidates;
  }


  private PsiElement outermostParenthesizedILExpression(PsiElement expr) {
    if (!(expr instanceof ILExpression)) return expr;
    ILExpression e = (ILExpression)expr;
    while (e.getParent() instanceof ILParenthesizedExpression parenthesized) {
      e = parenthesized;
    }
    return e;
  }
}
