// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.inspection;

import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.language.Language;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.editor.FileModificationService;
import consulo.language.editor.WriteCommandAction;
import consulo.language.editor.inspection.CleanupLocalInspectionTool;
import consulo.language.editor.inspection.CommonProblemDescriptor;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.LocalQuickFixAndIntentionActionOnPsiElement;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.inspection.QuickFix;
import consulo.language.editor.intention.BatchQuickFix;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.undoRedo.util.UndoUtil;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.TerraformLanguage;
import org.intellij.terraform.config.psi.TfElementGenerator;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLMethodCallExpression;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.ArrayList;
import java.util.List;

@ExtensionImpl
public class HCLSimplifyExpressionInspection extends LocalInspectionTool implements CleanupLocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return UtilKt.isTfOrTofuPsiFile(file) || file.getLanguage() == HCLLanguage.INSTANCE;
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return new MyEV(holder);
  }

  @Override
  public @Nullable Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "HCLSimplifyExpression";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.hclSimplifyExpressionInspectionDisplayName();
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HCLLocalize.terraformFilesInspectionGroupDisplayName();
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.WEAK_WARNING;
  }

  public static class MyEV extends HCLElementVisitor {
    private final ProblemsHolder holder;

    public MyEV(ProblemsHolder holder) {
      this.holder = holder;
    }

    public ProblemsHolder getHolder() {
      return holder;
    }

    @Override
    public void visitMethodCallExpression(HCLMethodCallExpression o) {
      HCLIdentifier method = o.getMethod();
      List<HCLExpression> args = o.getParameterList().getElements();

      // 'element(list, index)' -> 'list[index]'
      if (args.size() == 2 && "element".equals(method.getId())) {
        if (holder.isOnTheFly()) {
          holder.newProblem(HCLLocalize.hclSimplifyExpressionInspectionCouldBeReplacedWithListIndexingMessage())
            .range(o)
            .highlightType(ProblemHighlightType.WEAK_WARNING)
            .withFix(new ReplaceWithListIndexing(o))
            .create();
        }
      }
    }
  }

  public static class ReplaceWithListIndexing extends LocalQuickFixAndIntentionActionOnPsiElement implements BatchQuickFix<CommonProblemDescriptor> {
    public ReplaceWithListIndexing(HCLMethodCallExpression e) {
      super(e);
    }

    @Override
    public LocalizeValue getText() {
      return HCLLocalize.hclSimplifyExpressionInspectionReplaceWithListIndexingQuickFixText();
    }

    public LocalizeValue getFamilyName() {
      return HCLLocalize.hclSimplifyExpressionInspectionReplaceWithListIndexingQuickFixFamilyName();
    }

    @Override
    public boolean startInWriteAction() {
      return false;
    }

    @Override
    public boolean isAvailable(Project project, PsiFile psiFile, PsiElement startElement, PsiElement endElement) {
      if (psiFile.getLanguage() != HCLLanguage.INSTANCE && psiFile.getLanguage() != TerraformLanguage.INSTANCE) return false;
      return super.isAvailable(project, psiFile, startElement, endElement);
    }

    @Override
    public void invoke(Project project, PsiFile psiFile, @Nullable Editor editor, PsiElement startElement, PsiElement endElement) {
      if (!FileModificationService.getInstance().prepareFileForWrite(psiFile)) return;
      if (!(startElement instanceof HCLMethodCallExpression call)) return;
      HCLIdentifier method = call.getMethod();
      if (!"element".equals(method.getId()) || call.getParameterList().getElements().size() != 2) return;

      HCLExpression replacement = getReplacementValue(project, call);

      WriteCommandAction.writeCommandAction(project).withName(getText().get()).withGroupId(getFamilyName().get()).run(() -> {
        replace(project, psiFile, call, replacement);
      });
    }

    @Override
    public void applyFix(Project project,
                         CommonProblemDescriptor[] descriptors,
                         List<PsiElement> psiElementsToIgnore,
                         @Nullable Runnable refreshViews) {
      List<HCLMethodCallExpression> targets = new ArrayList<>();
      for (CommonProblemDescriptor descriptor : descriptors) {
        QuickFix[] fixes = descriptor.getFixes();
        if (fixes == null) continue;
        for (QuickFix fix : fixes) {
          if (fix instanceof ReplaceWithListIndexing replaceFix && replaceFix.getStartElement() instanceof HCLMethodCallExpression call) {
            targets.add(call);
          }
        }
      }

      if (!FileModificationService.getInstance().preparePsiElementsForWrite(targets)) return;

      UndoUtil.writeInRunUndoTransparentAction(() -> {
        for (HCLMethodCallExpression it : targets) {
          HCLExpression replacement = getReplacementValue(project, it);
          replace(project, Objects.requireNonNull(it.getContainingFile()), it, replacement);
        }
      });
      psiElementsToIgnore.addAll(targets);
      if (refreshViews != null) refreshViews.run();
    }

    private static HCLExpression getReplacementValue(Project project, HCLMethodCallExpression call) {
      List<HCLExpression> args = call.getParameterList().getElements();
      HCLExpression list = args.get(0);
      HCLExpression index = args.get(1);
      return new TfElementGenerator(project).createValue(list.getText() + '[' + index.getText() + ']');
    }

    private static void replace(Project project, PsiFile file, HCLExpression element, HCLExpression replacement) {
      CodeStyleManager.getInstance(project).performActionWithFormatterDisabled((Runnable)() -> {
        element.replace(replacement);
        file.subtreeChanged();
      });
    }
  }
}
