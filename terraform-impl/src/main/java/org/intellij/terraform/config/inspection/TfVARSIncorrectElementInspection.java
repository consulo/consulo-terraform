// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.progress.ProgressIndicatorProvider;
import consulo.codeEditor.Editor;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.LocalQuickFixAndIntentionActionOnPsiElement;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.HclTypeModelKt;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLBooleanLiteral;
import org.intellij.terraform.hcl.psi.HCLElementGenerator;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLNullLiteral;
import org.intellij.terraform.hcl.psi.HCLNumberLiteral;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.HCLValue;
import org.intellij.terraform.hcl.psi.impl.HCLStringLiteralMixin;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

@ExtensionImpl
public class TfVARSIncorrectElementInspection extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return UtilKt.isTfOrTofuPsiFile(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    PsiFile file = holder.getFile();
    if (!TfPsiPatterns.TerraformVariablesFile.accepts(file)) {
      return PsiElementVisitor.EMPTY_VISITOR;
    }

    return new MyEV(holder);
  }


  public class MyEV extends HCLElementVisitor {
    private final ProblemsHolder holder;

    public MyEV(ProblemsHolder holder) {
      this.holder = holder;
    }

    public ProblemsHolder getHolder() {
      return holder;
    }

    @Override
    @RequiredReadAction
    public void visitBlock(HCLBlock block) {
      ProgressIndicatorProvider.checkCanceled();
      if (!(block.getParent() instanceof HCLFile)) return;
      holder.newProblem(HCLLocalize.tfvarsUnsupportedElementInspectionOnlyKeyValuesAllowedErrorMessage())
        .range(block)
        .highlightType(ProblemHighlightType.GENERIC_ERROR_OR_WARNING)
        .create();
    }

    @Override
    @RequiredReadAction
    public void visitProperty(HCLProperty property) {
      // TODO: Support expressions
      if (!(property.getValue() instanceof HCLValue value)) return;
      if (property.getParent() instanceof HCLFile) {
        if (!(value instanceof HCLNumberLiteral) && !(value instanceof HCLObject) && !(value instanceof HCLArray)) {
          if (value instanceof HCLStringLiteral literal && literal.getQuoteSymbol() != '"') {
            holder.newProblem(HCLLocalize.tfvarsUnsupportedElementInspectionIllegalValueTypeErrorMessage())
              .range(value)
              .withOptionalFix(getQuoteFix(value))
              .create();
          }
        }
        if (property.getNameElement() instanceof HCLStringLiteral) {
          holder.newProblem(HCLLocalize.tfvarsUnsupportedElementInspectionNoQuotesInArgumentNameErrorMessage())
            .range(property.getNameElement())
            .highlightType(ProblemHighlightType.ERROR)
            .create();
        }
        String propertyName = property.getName();
        int dot = propertyName.indexOf('.');
        String vName = dot == -1 ? propertyName : propertyName.substring(0, dot);
        List<Variable> variables = ExtensionsKt.getTerraformModule(property).findVariables(vName);
        if (variables.isEmpty()) {
          // TODO: Add 'Define variable' quick fix.
          holder.newProblem(HCLLocalize.tfvarsUnsupportedElementInspectionUndefinedVariableErrorMessage(vName))
            .range(property.getNameElement())
            .highlightType(ProblemHighlightType.LIKE_UNKNOWN_SYMBOL)
            .create();
        }
        else if (!propertyName.contains(".")) {
          // TODO: Support Terraform 0.12
          String expected = variables.get(0).getTypeExpression() instanceof HCLValue typeValue ? typeValue.getName() : null;
          HclType actual = ExtensionsKt.getType(value);
          if ((Objects.equals(expected, "string") && !Types.SimpleValueTypes.contains(actual))
              || (Objects.equals(expected, "list") && !HclTypeModelKt.isListType(actual))
              || (Objects.equals(expected, "map") && !HclTypeModelKt.isObjectType(actual))) {
            String e = Objects.equals(expected, "string")
                       ? HCLLocalize.tfvarsUnsupportedElementInspectionIncorrectVariableTypeErrorMessageStringExpected().get()
                       : "'" + expected + "'";
            holder.newProblem(HCLLocalize.tfvarsUnsupportedElementInspectionIncorrectVariableTypeErrorMessage(e))
              .range(value)
              .create();
          }
        }
      }
    }
  }

  private static @Nullable LocalQuickFix getQuoteFix(HCLValue element) {
    if (element instanceof HCLStringLiteralMixin || element instanceof HCLIdentifier || element instanceof HCLNullLiteral || element instanceof HCLBooleanLiteral) {
      return new ConvertToHCLStringQuickFix(element);
    }
    return null;
  }

  public static class ConvertToHCLStringQuickFix extends LocalQuickFixAndIntentionActionOnPsiElement {
    public ConvertToHCLStringQuickFix(PsiElement element) {
      super(element);
    }

    @Override
    public LocalizeValue getText() {
      return HCLLocalize.tfvarsUnsupportedElementInspectionConvertToDoubleQuotedStringQuickFixName();
    }

    @Override
    @RequiredReadAction
    public void invoke(Project project, PsiFile file, @Nullable Editor editor, PsiElement element, PsiElement endElement) {
      String text;
      if (element instanceof HCLIdentifier || element instanceof HCLNullLiteral || element instanceof HCLBooleanLiteral) {
        text = element.getText();
      }
      else if (element instanceof HCLStringLiteral literal) {
        text = literal.getValue();
      }
      else {
        return;
      }
      element.replace(new HCLElementGenerator(project).createStringLiteral(text));
    }
  }

  @Override
  public String getShortName() {
    return "TfVARSIncorrectElement";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.tfvarsUnsupportedElementInspectionDisplayName();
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
    return HighlightDisplayLevel.WARNING;
  }

  @Override
  public @Nullable Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
