// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.inspection;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.progress.ProgressIndicatorProvider;
import consulo.codeEditor.Editor;
import consulo.document.util.TextRange;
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
import consulo.language.impl.psi.CompositePsiElement;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.psi.LeafPsiElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.undoRedo.util.UndoUtil;
import consulo.util.collection.SmartList;
import consulo.util.lang.Pair;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.TerraformLanguage;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.config.psi.TfElementGenerator;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hil.HILFileType;
import org.intellij.terraform.hil.psi.ILBinaryAdditionExpression;
import org.intellij.terraform.hil.psi.ILElementVisitor;
import org.intellij.terraform.hil.psi.ILExpression;
import org.intellij.terraform.hil.psi.ILExpressionHolder;
import org.intellij.terraform.hil.psi.ILIndexSelectExpression;
import org.intellij.terraform.hil.psi.ILLiteralExpression;
import org.intellij.terraform.hil.psi.ILSelectExpression;
import org.intellij.terraform.hil.psi.ILVariable;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

@ExtensionImpl
public class HILConvertToHCLInspection extends LocalInspectionTool implements CleanupLocalInspectionTool {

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
    return "HILConvertToHCL";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.hilConvertToHclInspectionDisplayName();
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

  private static boolean hasTemplateFragment(HCLStringLiteral o) {
    for (Pair<TextRange, String> fragment : o.getTextFragments()) {
      if (fragment.getSecond().startsWith("%{")) return true;
    }
    return false;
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
    public void visitStringLiteral(HCLStringLiteral o) {
      if (!o.getText().contains("${")) return;
      if (hasTemplateFragment(o)) return;

      Module module = ExtensionsKt.getTerraformModule(o);
      if (!module.isHCL2Supported()) return;

      SmartList<TextRange> convertible = new SmartList<>();

      findConvertibleInjections(o, (range, il) -> convertible.add(range));

      // For now Terraform 0.12 does not support string concatenation via '+' operator
      if (convertible.size() != 1) return;
      // For same reason we should match string fully
      if (convertible.get(0).getLength() != o.getTextLength() - 2) return;
      holder.newProblem(HCLLocalize.hilConvertToHclInspectionInterpolationCouldBeReplacedWithHcl2Message())
        .range(o)
        .highlightType(ProblemHighlightType.WEAK_WARNING)
        .withFix(new ConvertToHCLFix(o))
        .create();
    }
  }

  public static class ConvertToHCLFix extends LocalQuickFixAndIntentionActionOnPsiElement implements BatchQuickFix<CommonProblemDescriptor> {
    public ConvertToHCLFix(HCLStringLiteral e) {
      super(e);
    }

    @Override
    public LocalizeValue getText() {
      return HCLLocalize.hilConvertToHclInspectionConvertToHcl2QuickFixText();
    }

    public LocalizeValue getFamilyName() {
      return getText();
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
      if (!(startElement instanceof HCLStringLiteral literal)) return;
      HCLExpression newValue = getReplacementValue(project, literal);
      WriteCommandAction.writeCommandAction(project).withName(getText().get()).withGroupId(getFamilyName().get()).run(() -> {
        replace(project, psiFile, literal, newValue);
      });
    }

    @Override
    public void applyFix(Project project,
                         CommonProblemDescriptor[] descriptors,
                         List<PsiElement> psiElementsToIgnore,
                         @Nullable Runnable refreshViews) {
      List<HCLStringLiteral> targets = new ArrayList<>();
      for (CommonProblemDescriptor descriptor : descriptors) {
        QuickFix[] fixes = descriptor.getFixes();
        if (fixes == null) continue;
        for (QuickFix fix : fixes) {
          if (fix instanceof ConvertToHCLFix convertFix && convertFix.getStartElement() instanceof HCLStringLiteral literal) {
            targets.add(literal);
          }
        }
      }

      if (!FileModificationService.getInstance().preparePsiElementsForWrite(targets)) return;

      UndoUtil.writeInRunUndoTransparentAction(() -> {
        for (HCLStringLiteral it : targets) {
          HCLExpression replacement = getReplacementValue(project, it);
          replace(project, Objects.requireNonNull(it.getContainingFile()), it, replacement);
        }
      });
      psiElementsToIgnore.addAll(targets);
      if (refreshViews != null) refreshViews.run();
    }

    private static String getReplacementText(HCLStringLiteral element) {
      SmartList<Pair<TextRange, String>> injections = new SmartList<>();
      findConvertibleInjections(element, (range, il) -> injections.add(Pair.create(range, convert(il))));
      injections.sort(Comparator.comparingInt(it -> it.getFirst().getStartOffset()));

      String initialText = element.getText();
      SmartList<String> parts = new SmartList<>();

      int offset = 1;
      for (Pair<TextRange, String> injection : injections) {
        TextRange range = injection.getFirst();
        if (range.getStartOffset() > offset) {
          parts.add("\"" + initialText.substring(offset, range.getStartOffset()) + "\"");
        }
        parts.add(injection.getSecond());
        offset = range.getEndOffset();
      }
      if (offset < (initialText.length() - 1)) {
        parts.add("\"" + initialText.substring(offset, initialText.length() - 1) + "\"");
      }
      if (parts.size() == 1 && HCLPsiUtil.isPropertyKey(element) &&
          (HCLPsiUtil.isUnderPropertyUnderPropertyWithObjectValue(element) || HCLPsiUtil.isUnderPropertyInsideObjectArgument(element))) {
        // special case for object property key
        return "(" + parts.get(0) + ")";
      }
      return String.join(" + ", parts);
    }

    public static HCLExpression getReplacementValue(Project project, HCLStringLiteral literal) {
      return new TfElementGenerator(project).createValue(getReplacementText(literal));
    }

    private static void replace(Project project, PsiFile file, HCLExpression element, HCLExpression replacement) {
      CodeStyleManager.getInstance(project).performActionWithFormatterDisabled((Runnable)() -> {
        element.replace(replacement);
        file.subtreeChanged();
      });
    }
  }

  private static boolean isConvertible(ILExpressionHolder root) {
    // Don't convert empty interpolations for now
    if (root.getExpression() == null) return false;
    boolean[] convertible = {true};
    root.acceptChildren(new ILElementVisitor() {
      @Override
      public void visitElement(PsiElement element) {
        ProgressIndicatorProvider.checkCanceled();
        if (convertible[0]) element.acceptChildren(this);
      }

      @Override
      public void visitILExpressionHolder(ILExpressionHolder o) {
        convertible[0] = false;
      }

      // For now Terraform 0.12 does not support string concatenation via '+' operator
      @Override
      public void visitILBinaryAdditionExpression(ILBinaryAdditionExpression o) {
        ILExpression left = o.getLeftOperand();
        ILExpression right = o.getLeftOperand();
        HclType lType = ExtensionsKt.getType(left);
        HclType rType = ExtensionsKt.getType(right);
        if (Objects.equals(lType, Types.String)) {
          convertible[0] = false;
          return;
        }
        if (Objects.equals(rType, Types.String)) {
          convertible[0] = false;
          return;
        }
        super.visitILBinaryAdditionExpression(o);
      }

      @Override
      public void visitILSelectExpression(ILSelectExpression o) {
        ILExpression field = o.getField();
        if (field instanceof ILLiteralExpression) {
          if (field.getText().contains("${")) {
            convertible[0] = false;
            return;
          }
        }
        else if (field instanceof ILExpressionHolder) {
          convertible[0] = false;
          return;
        }
        else if (field instanceof ILVariable) {
          String text = field.getText();
          if (Character.isDigit(text.charAt(0))) {
            // TF 0.12 does not support IDs starting with digit, our HCL2 parser does not support them too
            convertible[0] = false;
            return;
          }
        }
        super.visitILSelectExpression(o);
      }
    });
    return convertible[0];
  }

  private static String convert(ILExpressionHolder root) {
    StringBuilder sb = new StringBuilder();
    convert(root, sb);
    return sb.toString();
  }

  private static void convert(PsiElement e, StringBuilder sb) {
    if (e instanceof ILIndexSelectExpression indexSelect) {
      convert(indexSelect.getFrom(), sb);
      sb.append('[');
      convert(Objects.requireNonNull(indexSelect.getField()), sb);
      sb.append(']');
    }
    else if (e instanceof ILSelectExpression select) {
      ILExpression field = select.getField();
      convert(select.getFrom(), sb);
      if (field instanceof ILLiteralExpression literal && literal.getNumber() != null) {
        sb.append('[').append(field.getText()).append(']');
        return;
      }
      sb.append('.');
      convert(Objects.requireNonNull(select.getField()), sb);
    }
    else if (e instanceof ILExpressionHolder holder) {
      convert(Objects.requireNonNull(holder.getExpression()), sb);
    }
    else if (e instanceof LeafPsiElement) {
      sb.append(e.getText());
    }
    else if (e instanceof CompositePsiElement) {
      for (PsiElement it : e.getChildren()) {
        convert(it, sb);
      }
    }
    else {
      sb.append(e.getText());
    }
  }

  private static void findConvertibleInjections(HCLStringLiteral o, BiConsumer<TextRange, ILExpressionHolder> consumer) {
    if (hasTemplateFragment(o)) return;
    InjectedLanguageManager.getInstance(o.getProject()).enumerate(o, (injectedPsi, places) -> {
      ProgressIndicatorProvider.checkCanceled();
      if (injectedPsi.getFileType() == HILFileType.INSTANCE) {
        PsiElement root = injectedPsi.getFirstChild();
        if (root == injectedPsi.getLastChild() && root instanceof ILExpressionHolder holder && places.size() == 1) {
          if (isConvertible(holder)) {
            consumer.accept(places.get(0).getRangeInsideHost(), holder);
          }
        }
      }
    });
  }
}
