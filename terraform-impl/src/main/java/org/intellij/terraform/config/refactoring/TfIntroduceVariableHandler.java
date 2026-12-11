// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.refactoring;

import consulo.annotation.access.RequiredReadAction;
import consulo.application.Application;
import consulo.codeEditor.CaretModel;
import consulo.codeEditor.Editor;
import consulo.codeEditor.SelectionModel;
import consulo.document.Document;
import consulo.language.editor.CodeInsightUtilCore;
import consulo.language.editor.WriteCommandAction;
import consulo.language.editor.refactoring.RefactoringBundle;
import consulo.language.editor.refactoring.event.RefactoringEventData;
import consulo.language.editor.refactoring.event.RefactoringEventListener;
import consulo.language.editor.refactoring.introduce.IntroduceTargetChooser;
import consulo.language.editor.refactoring.introduce.inplace.InplaceVariableIntroducer;
import consulo.language.editor.refactoring.introduce.inplace.OccurrencesChooser;
import consulo.language.editor.refactoring.util.CommonRefactoringUtil;
import consulo.language.editor.template.TemplateManager;
import consulo.language.editor.template.TemplateState;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiWhiteSpace;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.util.collection.SmartList;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.config.psi.TfElementGenerator;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.navigation.HCLQualifiedNameProvider;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLLiteral;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hil.refactoring.ILIntroduceVariableHandler;
import org.intellij.terraform.hil.refactoring.ILRefactoringUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class TfIntroduceVariableHandler extends BaseIntroduceVariableHandler<HCLElement> {
  @RequiredReadAction
  public static @Nullable HCLElement getSelectedExpression(Project project,
                                                           PsiFile file,
                                                           PsiElement element1,
                                                           PsiElement element2) {
    PsiElement parent = PsiTreeUtil.findCommonParent(element1, element2);
    if (parent != null && !(parent instanceof HCLElement)) {
      parent = PsiTreeUtil.getParentOfType(parent, HCLElement.class);
    }
    if (parent == null) {
      return null;
    }
    if (!(parent instanceof HCLElement hclParent)) {
      return null;
    }
    if (element1 == PsiTreeUtil.getDeepestFirst(parent) && element2 == PsiTreeUtil.getDeepestLast(parent)) {
      return hclParent;
    }
    return null;
  }

  private final IntroduceValidator validator = new IntroduceValidator();

  public IntroduceValidator getValidator() {
    return validator;
  }

  @Override
  protected IntroduceOperation createOperation(Editor editor, PsiFile file, Project project) {
    return new IntroduceOperation(project, editor, file, null);
  }

  @Override
  @RequiredUIAccess
  public void performAction(BaseIntroduceOperation<HCLElement> operation) {
    if (!(operation instanceof IntroduceOperation introduceOperation)) return;
    PsiFile file = introduceOperation.getFile();
    if (!CommonRefactoringUtil.checkReadOnlyStatus(file)) {
      return;
    }
    Editor editor = introduceOperation.getEditor();
    if (editor.getSettings().isVariableInplaceRenameEnabled()) {
      TemplateState templateState = TemplateManager.getInstance(introduceOperation.getProject()).getTemplateState(introduceOperation.getEditor());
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
      if (smartIntroduce(introduceOperation)) {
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
    Project project = introduceOperation.getProject();
    if (element1 == null || element2 == null) {
      showCannotPerformError(project, editor);
      return;
    }

    element1 = getSelectedExpression(project, file, element1, element2);
    if (element1 == null || !isValidIntroduceVariant(element1)) {
      showCannotPerformError(project, editor);
      return;
    }

    if (!checkIntroduceContext(file, editor, element1)) {
      return;
    }
    introduceOperation.setElement(element1);
    performActionOnElement(introduceOperation);
  }

  @RequiredUIAccess
  private boolean smartIntroduce(IntroduceOperation operation) {
    Editor editor = operation.getEditor();
    PsiFile file = operation.getFile();
    int offset = editor.getCaretModel().getOffset();
    PsiElement elementAtCaret = file.findElementAt(offset);
    if ((elementAtCaret instanceof PsiWhiteSpace && offset == elementAtCaret.getTextOffset() || elementAtCaret == null) && offset > 0) {
      elementAtCaret = file.findElementAt(offset - 1);
    }
    if (!checkIntroduceContext(file, editor, elementAtCaret) || elementAtCaret == null) return true;

    List<HCLElement> expressions = new SmartList<>();
    PsiTreeUtil.treeWalkUp(elementAtCaret, null, (elem, prev) -> {
      // For now only property values could be replaced, stop if block or property is reached
      if (elem instanceof PsiFile || elem instanceof HCLBlock || elem instanceof HCLProperty) return false;
      if (elem instanceof HCLElement hclElement && isValidIntroduceVariant(hclElement)) {
        expressions.add(hclElement);
      }
      return true;
    });
    if (expressions.isEmpty()) {
      return false;
    }
    else if (expressions.size() == 1 || Application.get().isUnitTestMode()) {
      operation.setElement(expressions.get(0));
      performActionOnElement(operation);
      return true;
    }
    else {
      IntroduceTargetChooser.showChooser(editor, expressions, expression -> {
        operation.setElement(expression);
        performActionOnElement(operation);
      }, HCLElement::getText);
      return true;
    }
  }


  @RequiredUIAccess
  protected boolean checkIntroduceContext(PsiFile file, Editor editor, @Nullable PsiElement element) {
    if (!isValidIntroduceContext(element)) {
      showCannotPerformError(file.getProject(), editor);
      return false;
    }
    return true;
  }

  protected boolean isValidIntroduceContext(@Nullable PsiElement element) {
    // TODO: Investigate cases when refactoring should not be supported
    return element != null;
  }

  @RequiredReadAction
  private static boolean isValidIntroduceVariant(PsiElement element) {
    // For now only property values could be replaces
    if (HCLTokenTypes.STRING_LITERALS.contains(element.getNode().getElementType())) return isValidIntroduceVariant(Objects.requireNonNull(element.getParent()));
    if (!(element instanceof HCLStringLiteral)) return false;
    if (!(element.getParent() instanceof HCLProperty property)) return false;
    return property.getValue() == element;
  }

  @RequiredUIAccess
  private void performActionOnElement(IntroduceOperation operation) {
    PsiElement element = operation.getElement();
    HCLElement initializer = (HCLElement)element;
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

  @RequiredUIAccess
  protected void performActionOnElementOccurrences(IntroduceOperation operation) {
    Editor editor = operation.getEditor();
    if (editor.getSettings().isVariableInplaceRenameEnabled()) {
      ensureName(operation);
      if (operation.isReplaceAll()) {
        performInplaceIntroduce(operation);
      }
      else {
        OccurrencesChooser.<PsiElement>simpleChooser(editor).showChooser(operation.getElement(), operation.getOccurrences(), replaceChoice -> {
          operation.setReplaceAll(replaceChoice == OccurrencesChooser.ReplaceChoice.ALL);
          performInplaceIntroduce(operation);
        });
      }
    }
    else {
      performIntroduceWithDialog(operation);
    }
  }


  @RequiredUIAccess
  protected void performInplaceIntroduce(IntroduceOperation operation) {
    PsiElement statement = performRefactoring(operation);
    if (statement instanceof HCLBlock block) {
      List<PsiElement> occurrences = operation.getOccurrences();
      PsiElement occurrence = ILIntroduceVariableHandler.findOccurrenceUnderCaret(occurrences, operation.getEditor());
      operation.getEditor().getCaretModel().moveToOffset(block.getTextOffset());
      // TODO: Uncomment once have idea hw to change name of variable from it's usage
      InplaceVariableIntroducer<PsiElement> introducer =
        new InplaceVariableIntroducer<>(block, operation.getEditor(), operation.getProject(),
                                        HCLLocalize.hilInplaceVariableIntroducerTitle().get(),
                                        operation.getOccurrences().toArray(PsiElement.EMPTY_ARRAY), null) {
          @Override
          protected @Nullable PsiElement checkLocalScope() {
            return block.getContainingFile();
          }
        };
      Collection<String> suggestedNames = operation.getSuggestedNames();
      introducer.performInplaceRefactoring(suggestedNames != null ? new LinkedHashSet<>(suggestedNames) : new LinkedHashSet<>());
    }
  }

  @RequiredUIAccess
  protected void performIntroduceWithDialog(IntroduceOperation operation) {
    Project project = operation.getProject();
    if (Application.get().isUnitTestMode()) {
      ensureName(operation);
    }
    if (operation.getName() == null) {
      VariableIntroduceDialog dialog = new VariableIntroduceDialog(project, HCLLocalize.introduceVariableTitle(), validator, operation);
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


  @RequiredUIAccess
  protected @Nullable PsiElement performRefactoring(IntroduceOperation operation) {
    PsiElement declaration = createDeclaration(operation);
    if (declaration == null) {
      showCannotPerformError(operation.getProject(), operation.getEditor());
      return null;
    }

    declaration = performReplace(declaration, operation);
    declaration = declaration != null ? CodeInsightUtilCore.forcePsiPostprocessAndRestoreElement(declaration) : null;
    return declaration;
  }

  @RequiredReadAction
  private static @Nullable PsiElement createDeclaration(IntroduceOperation operation) {
    HCLElement expr = operation.getInitializer();
    if (expr == null) return null;
    String name = operation.getName();
    if (name == null) return null;
    HclType type = getExpectedType(expr);
    if (type == null && expr instanceof BaseExpression baseExpression) {
      type = ExtensionsKt.getType(baseExpression);
    }
    if (type == null) {
      type = Types.String;
    }
    return new TfElementGenerator(operation.getProject()).createVariable(name, type, expr);
  }


  @RequiredUIAccess
  private @Nullable PsiElement performReplace(PsiElement declaration,
                                              IntroduceOperation operation) {
    HCLElement expression = operation.getInitializer();
    assert expression != null;
    Project project = operation.getProject();
    return WriteCommandAction.writeCommandAction(expression.getContainingFile()).compute(() -> {
      try {
        RefactoringEventData afterData = new RefactoringEventData();
        afterData.addElement(declaration);
        project.getMessageBus().syncPublisher(RefactoringEventListener.class)
          .refactoringStarted(ILIntroduceVariableHandler.REFACTORING_ID, afterData);

        PsiElement result = addDeclaration(operation, declaration);

        String name = operation.getName();
        assert name != null;
        PsiElement newExpression = createExpression(project, name);

        if (operation.isReplaceAll()) {
          List<PsiElement> newOccurrences = new ArrayList<>();
          for (PsiElement occurrence : operation.getOccurrences()) {
            PsiElement replaced = replaceExpression(occurrence, newExpression);
            newOccurrences.add(replaced);
          }
          operation.setOccurrences(newOccurrences);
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
          .refactoringDone(ILIntroduceVariableHandler.REFACTORING_ID, afterData);
      }
    });
  }

  private static PsiElement createExpression(Project project, String name) {
    return new TfElementGenerator(project).createStringLiteral("${var." + name + "}");
  }

  protected PsiElement replaceExpression(PsiElement expression, PsiElement newExpression) {
    return expression.replace(newExpression);
  }

  @RequiredUIAccess
  private static @Nullable PsiElement addDeclaration(IntroduceOperation operation, PsiElement declaration) {
    HCLElement initializer = operation.getInitializer();
    PsiElement anchor = operation.isReplaceAll()
                        ? ILIntroduceVariableHandler.findAnchor(operation.getOccurrences())
                        : (initializer != null ? ILIntroduceVariableHandler.findAnchor(initializer) : null);
    if (anchor == null) {
      CommonRefactoringUtil.showErrorHint(
        operation.getProject(),
        operation.getEditor(),
        LocalizeValue.of(RefactoringBundle.getCannotRefactorMessage(HCLLocalize.refactoringIntroduceAnchorError().get())),
        HCLLocalize.refactoringIntroduceError(), null
      );
      return null;
    }
    return Objects.requireNonNull(anchor.getParent()).addBefore(declaration, anchor);
  }


  protected List<PsiElement> getOccurrences(@Nullable PsiElement element, HCLElement expression) {
    // TODO: ???
    PsiElement context = null; //PsiTreeUtil.getParentOfType(element, ILExpressionHolder::class.java, true) ?: element
    if (context == null) {
      context = expression.getContainingFile();
    }
    // TODO: Filter our occurrences in places where interpolations cannot be used, e.g. variable 'default' property
    return ILRefactoringUtil.getOccurrences(expression, context);
  }

  @RequiredReadAction
  private Collection<String> getSuggestedNames(HCLElement expression) {
    Collection<String> candidates = generateSuggestedNames(expression);

    List<String> res = new ArrayList<>();
    for (String candidate : candidates) {
      if (validator.checkPossibleName(candidate, expression)) {
        res.add(candidate);
      }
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

  protected void ensureName(IntroduceOperation operation) {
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

  @RequiredReadAction
  protected Collection<String> generateSuggestedNames(HCLElement expression) {
    LinkedHashSet<String> candidates = new LinkedHashSet<>();
    String text = expression.getText();
    PsiElement parent = expression.getParent();
    if (parent instanceof HCLProperty property) {
      candidates.add(property.getName());
    }
    String qualifiedName = HCLQualifiedNameProvider.getQualifiedName(parent);
    if (qualifiedName != null) {
      candidates.add(qualifiedName);
    }
    if (text != null) {
      candidates.addAll(ILRefactoringUtil.generateNames(text));
    }
    HclType type = getExpectedType(expression);
    if (type == null && expression instanceof BaseExpression baseExpression) {
      type = ExtensionsKt.getType(baseExpression);
    }
    if (type != null) {
      candidates.addAll(ILRefactoringUtil.generateNamesByType(type.getPresentableText()));
    }
    return candidates;
  }

  @RequiredReadAction
  private static @Nullable HclType getExpectedType(HCLElement element) {
    if (element instanceof HCLProperty property) {
      PsiElement p = property.getParent();
      PsiElement pp = p != null ? p.getParent() : null;
      if (pp instanceof HCLBlock block) {
        Map<String, PropertyOrBlockType> properties = TfModelHelper.getBlockProperties(block);
        return properties.get(property.getName()) instanceof PropertyType propertyType ? propertyType.getType() : null;
      }
    }
    else if (element instanceof HCLLiteral) {
      return element.getParent() instanceof HCLElement parent ? getExpectedType(parent) : null;
    }
    return null;
  }
}
