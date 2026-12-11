// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.codeinsight;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.access.RequiredWriteAction;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.application.Application;
import consulo.application.progress.Task;
import consulo.codeEditor.Editor;
import consulo.codeEditor.util.EditorModificationUtil;
import consulo.document.Document;
import consulo.document.util.TextRange;
import consulo.language.ast.IElementType;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.editor.AutoPopupController;
import consulo.language.editor.WriteCommandAction;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.InsertionContext;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.inspection.QuickFix;
import consulo.language.editor.inspection.scheme.InspectionManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.SmartPointerManager;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.util.lang.Pair;
import consulo.util.lang.StringUtil;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.inspection.AddResourcePropertiesFix;
import org.intellij.terraform.config.inspection.MissingPropertyVisitor;
import org.intellij.terraform.config.model.ProviderType;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.config.psi.TfElementGenerator;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Singleton
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
public class TfInsertHandlerService {
  private final Project project;

  @Inject
  public TfInsertHandlerService(Project project) {
    this.project = project;
  }

  public Project getProject() {
    return project;
  }

  public static TfInsertHandlerService getInstance(Project project) {
    return project.getInstance(TfInsertHandlerService.class);
  }

  public static boolean isNextNameOnTheSameLine(PsiElement element, Document document) {
    PsiElement right;
    IElementType elementType = element.getNode() != null ? element.getNode().getElementType() : null;
    if (element instanceof HCLIdentifier || element instanceof HCLStringLiteral) {
      right = HCLPsiUtil.getNextSiblingNonWhiteSpace(element);
    }
    else if (elementType != null && HCLTokenTypes.IDENTIFYING_LITERALS.contains(elementType)) {
      if (element.getParent() instanceof HCLIdentifier) {
        right = HCLPsiUtil.getNextSiblingNonWhiteSpace(element.getParent());
      }
      else return true;
    }
    else return true;
    if (right == null) return true;
    TextRange range = right.getNode().getTextRange();
    return document.getLineNumber(range.getStartOffset()) == document.getLineNumber(element.getTextRange().getEndOffset());
  }

  public static void scheduleBasicCompletion(InsertionContext context) {
    context.setLaterRunnable(() ->
      AutoPopupController.getInstance(context.getProject()).showCompletionPopup(context.getEditor(), CompletionType.BASIC, true, false, true)
    );
  }

  public static void addArguments(int count, Editor editor) {
    EditorModificationUtil.insertStringAtCaret(editor, StringUtil.repeat(" \"\"", count));
  }

  public static void addBraces(Editor editor) {
    EditorModificationUtil.insertStringAtCaret(editor, " {}");
    editor.getCaretModel().moveToOffset(editor.getCaretModel().getOffset() - 1);
  }

  @RequiredReadAction
  public void addBlockRequiredProperties(PsiFile file, Editor editor, Project project) {
    HCLBlock block = PsiTreeUtil.getParentOfType(file.findElementAt(editor.getCaretModel().getOffset()), HCLBlock.class);
    if (block == null) return;
    SmartPsiElementPointer<HCLBlock> blockPointer = SmartPointerManager.createPointer(block);
    addHCLBlockRequiredProperties(project, blockPointer);
  }

  private void addHCLBlockRequiredProperties(Project project, SmartPsiElementPointer<HCLBlock> pointer) {
    Task.Backgroundable.queue(project, HCLLocalize.progressTitleAddingRequiredProperties(), true, indicator -> {
      AtomicBoolean hasChanges = new AtomicBoolean();
      do {
        hasChanges.set(false);
        Application.get().invokeAndWait(() -> {
          List<Pair<ProblemDescriptor, AddResourcePropertiesFix>> fixes = processBlockInspections(pointer);
          WriteCommandAction.writeCommandAction(project)
            .withName(HCLLocalize.terraformAddRequiredPropertiesCommandName().get())
            .run(() -> hasChanges.set(applyFixes(fixes, project)));
        });
      }
      while (hasChanges.get());
    });
  }

  private static boolean applyFixes(List<Pair<ProblemDescriptor, AddResourcePropertiesFix>> fixes, Project project) {
    for (Pair<ProblemDescriptor, AddResourcePropertiesFix> it : fixes) {
      it.getSecond().applyFix(project, it.getFirst());
    }
    return !fixes.isEmpty();
  }

  @RequiredReadAction
  private List<Pair<ProblemDescriptor, AddResourcePropertiesFix>> processBlockInspections(SmartPsiElementPointer<HCLBlock> pointer) {
    HCLBlock element = pointer.getElement();
    if (element == null) return List.of();
    ProblemsHolder holder = InspectionManager.getInstance(project).createProblemsHolder(element.getContainingFile(), true);
    element.accept(MissingPropertyVisitor.create(holder, true));
    List<Pair<ProblemDescriptor, AddResourcePropertiesFix>> fixPairs = new ArrayList<>();
    for (ProblemDescriptor inspectionResult : holder.getResults()) {
      QuickFix[] fixes = inspectionResult.getFixes();
      if (fixes == null) continue;
      for (QuickFix fix : fixes) {
        if (fix instanceof AddResourcePropertiesFix addFix) {
          fixPairs.add(Pair.create(inspectionResult, addFix));
        }
      }
    }
    return fixPairs;
  }

  @RequiredWriteAction
  public void addRequiredProvidersBlockToConfig(ProviderType provider, @Nullable HCLBlock existingTerraformBlock, PsiFile file) {
    TfElementGenerator elementGenerator = new TfElementGenerator(project);
    HCLBlock terraformBlock = existingTerraformBlock != null
                              ? existingTerraformBlock
                              : (HCLBlock) file.addBefore(elementGenerator.createBlock(Constants.HCL_TERRAFORM_IDENTIFIER), file.getFirstChild());
    HCLBlock requiredProvidersBlock = null;
    for (HCLBlock it : PsiTreeUtil.findChildrenOfType(terraformBlock, HCLBlock.class)) {
      if (TfPsiPatterns.TfRequiredProvidersBlock.accepts(it)) {
        requiredProvidersBlock = it;
        break;
      }
    }
    if (requiredProvidersBlock == null) {
      HCLObject terraformObject = terraformBlock.getObject();
      requiredProvidersBlock = terraformObject != null
                               ? (HCLBlock) terraformObject.addBefore(elementGenerator.createBlock(Constants.HCL_TERRAFORM_REQUIRED_PROVIDERS),
                                                                     terraformObject.getLastChild())
                               : null;
    }
    if (requiredProvidersBlock == null) return;

    PsiElement providerProperty = elementGenerator.createRequiredProviderProperty(provider);
    HCLObject requiredProvidersObject = requiredProvidersBlock.getObject();
    if (requiredProvidersObject != null) {
      requiredProvidersObject.addBefore(providerProperty, requiredProvidersObject.getLastChild());
    }
    CodeStyleManager.getInstance(project).reformatText(requiredProvidersBlock.getContainingFile(), List.of(terraformBlock.getTextRange()));
  }
}
