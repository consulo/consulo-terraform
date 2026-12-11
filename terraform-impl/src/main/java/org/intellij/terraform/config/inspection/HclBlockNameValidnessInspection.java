// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.WriteAction;
import consulo.codeEditor.Editor;
import consulo.document.util.TextRange;
import consulo.language.Language;
import consulo.language.editor.AutoPopupController;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.LocalQuickFixAndIntentionActionOnPsiElement;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.inspection.SuppressQuickFix;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.editor.refactoring.RefactoringFactory;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.codeinsight.TfInsertHandlerService;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.config.refactoring.TfElementRenameValidator;
import org.intellij.terraform.config.refactoring.TfElementRenameValidatorKt;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class HclBlockNameValidnessInspection extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return UtilKt.isHclCompatiblePsiFile(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return new MyEV(holder);
  }

  @Override
  public SuppressQuickFix[] getBatchSuppressActions(@Nullable PsiElement element) {
    return super.getBatchSuppressActions(PsiTreeUtil.getParentOfType(element, HCLBlock.class, false));
  }

  public static class MyEV extends HCLElementVisitor {
    private final ProblemsHolder holder;

    public MyEV(ProblemsHolder holder) {
      this.holder = holder;
    }

    @Override
    @RequiredReadAction
    public void visitStringLiteral(HCLStringLiteral o) {
      if (!(o.getParent() instanceof HCLBlock parent)) return;
      if (parent.getNameIdentifier() != o) return;
      if (o.getValue().isBlank()) {
        holder.newProblem(HCLLocalize.blockNameValidnessInspectionBlockNameShouldNotBeEmptyErrorMessage())
          .range(o)
          .highlightType(ProblemHighlightType.GENERIC_ERROR_OR_WARNING)
          .create();
      }
    }

    @Override
    @RequiredReadAction
    public void visitBlock(HCLBlock o) {
      TfElementRenameValidator validator = new TfElementRenameValidator();
      PsiElement identifier = o.getNameIdentifier();
      if (identifier != null) {
        if (!validator.isInputValid(o.getName(), o)) {
          holder.newProblem(HCLLocalize.blockNameValidnessInspectionInvalidNameErrorMessage())
            .range(identifier)
            .highlightType(ProblemHighlightType.GENERIC_ERROR_OR_WARNING)
            .withFix(RenameBlockFix.INSTANCE)
            .create();
        }
      }

      BlockType type = TfModelHelper.getAbstractBlockType(o);
      if (type == null) return;
      HCLElement[] nameElements = o.getNameElements();

      int required = (type.getArgs() + 1) - nameElements.length;
      if (required == 0) return;
      if (required > 0) {
        HCLElement last = nameElements[nameElements.length - 1];
        TextRange range = new TextRange(nameElements[0].getStartOffsetInParent(), last.getStartOffsetInParent() + last.getTextLength());
        holder.newProblem(HCLLocalize.blockNameValidnessInspectionMissingBlockNameErrorMessage(required))
          .range(o, range)
          .highlightType(ProblemHighlightType.GENERIC_ERROR_OR_WARNING)
          .withFix(new AddNameElementsQuickFix(o))
          .create();
      }
      else {
        int extraCount = -1 * required;
        HCLElement first = nameElements[nameElements.length - extraCount];
        HCLElement last = nameElements[nameElements.length - 1];
        TextRange range = new TextRange(first.getStartOffsetInParent(), last.getStartOffsetInParent() + last.getTextLength());
        holder.newProblem(HCLLocalize.blockNameValidnessInspectionExtraBlockNameErrorMessage())
          .range(o, range)
          .withFix(new RemoveExtraNameElementsQuickFix(o))
          .create();
      }
    }
  }

  public static class AddNameElementsQuickFix extends LocalQuickFixAndIntentionActionOnPsiElement {
    public AddNameElementsQuickFix(HCLBlock element) {
      super(element);
    }

    @Override
    public LocalizeValue getText() {
      return HCLLocalize.blockNameValidnessInspectionAddNameQuickFixName();
    }

    @Override
    public boolean startInWriteAction() {
      return false;
    }

    @Override
    @RequiredReadAction
    public void invoke(Project project, PsiFile psiFile, @Nullable Editor editor, PsiElement startElement, PsiElement endElement) {
      if (!(startElement instanceof HCLBlock block)) return;
      if (editor == null) return;
      if (!TfPsiPatterns.TerraformConfigFile.accepts(block.getContainingFile())) return;
      BlockType type = TfModelHelper.getAbstractBlockType(block);
      if (type == null) return;
      HCLElement[] nameElements = block.getNameElements();
      int required = (type.getArgs() + 1) - nameElements.length;
      if (required <= 0) return;

      WriteAction.run(() -> {
        HCLElement last = nameElements[nameElements.length - 1];
        int offset = last.getTextOffset() + last.getTextLength();
        editor.getCaretModel().moveToOffset(offset);
        TfInsertHandlerService.addArguments(required, editor);
        editor.getCaretModel().moveToOffset(offset + required * 3 - 1);
      });
      AutoPopupController.getInstance(project).scheduleAutoPopup(editor, CompletionType.BASIC, null);
    }
  }

  public static class RemoveExtraNameElementsQuickFix extends LocalQuickFixAndIntentionActionOnPsiElement {
    public RemoveExtraNameElementsQuickFix(HCLBlock element) {
      super(element);
    }

    @Override
    public LocalizeValue getText() {
      return HCLLocalize.blockNameValidnessInspectionRemoveNameQuickFixName();
    }

    @Override
    @RequiredReadAction
    public void invoke(Project project, PsiFile file, @Nullable Editor editor, PsiElement startElement, PsiElement endElement) {
      if (!(startElement instanceof HCLBlock block)) return;
      HCLObject obj = block.getObject();
      if (obj == null) return;
      if (!TfPsiPatterns.TerraformConfigFile.accepts(block.getContainingFile())) return;
      BlockType type = TfModelHelper.getAbstractBlockType(block);
      if (type == null) return;
      HCLElement[] nameElements = block.getNameElements();
      int extra = nameElements.length - (type.getArgs() + 1);
      if (extra <= 0) return;
      HCLElement firstToRemove = nameElements[nameElements.length - extra];
      HCLElement lastToRemove = nameElements[nameElements.length - 1];
      PsiElement end = obj.getPrevSibling();
      if (end == null || end.textContains('\n')) end = lastToRemove;
      block.deleteChildRange(firstToRemove, end);
    }
  }

  private static final class RenameBlockFix implements LocalQuickFix {
    static final RenameBlockFix INSTANCE = new RenameBlockFix();

    @Override
    public LocalizeValue getName() {
      return HCLLocalize.blockNameValidnessInspectionRenameBlockQuickFixName();
    }

    @Override
    public boolean startInWriteAction() {
      return false;
    }

    @Override
    @RequiredReadAction
    public void applyFix(Project project, ProblemDescriptor descriptor) {
      PsiElement element = descriptor.getPsiElement();
      if (!(element instanceof HCLStringLiteral literal) || !(literal.getParent() instanceof HCLBlock block)) return;
      String newName = "new_name";
      if (!TfElementRenameValidatorKt.isValidHclIdentifier(newName)) {
        for (int i = 2; ; i++) {
          String candidate = newName + i;
          if (TfElementRenameValidatorKt.isValidHclIdentifier(candidate)) {
            newName = candidate;
            break;
          }
        }
      }
      RefactoringFactory.getInstance(project).createRename(block, newName).run();
    }
  }

  @Override
  public String getShortName() {
    return "HclBlockNameValidness";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.blockNameValidnessInspectionDisplayName();
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HCLLocalize.hclFilesInspectionGroupDisplayName();
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.ERROR;
  }

  @Override
  public @Nullable Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
