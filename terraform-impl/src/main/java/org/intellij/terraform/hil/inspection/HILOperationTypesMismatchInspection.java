// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.inspection;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.progress.ProgressIndicatorProvider;
import consulo.language.Language;
import consulo.language.ast.IElementType;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.hil.GoUtil;
import org.intellij.terraform.hil.HILElementTypes;
import org.intellij.terraform.hil.HILLanguage;
import org.intellij.terraform.hil.HILTypes;
import org.intellij.terraform.hil.psi.ILBinaryExpression;
import org.intellij.terraform.hil.psi.ILConditionalExpression;
import org.intellij.terraform.hil.psi.ILElementVisitor;
import org.intellij.terraform.hil.psi.ILExpression;
import org.intellij.terraform.hil.psi.ILLiteralExpression;
import org.intellij.terraform.hil.psi.ILUnaryExpression;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

@ExtensionImpl
public class HILOperationTypesMismatchInspection extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    PsiFile topLevelFile = InjectedLanguageManager.getInstance(file.getProject()).getTopLevelFile(file);
    return UtilKt.isTfOrTofuPsiFile(topLevelFile);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return new MyEV(holder);
  }

  @Override
  public @Nullable Language getLanguage() {
    return HILLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "HILOperationTypesMismatch";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.hilOperationTypesMismatchInspectionDisplayName();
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
    return HighlightDisplayLevel.ERROR;
  }

  public static class MyEV extends ILElementVisitor {
    private final ProblemsHolder holder;

    public MyEV(ProblemsHolder holder) {
      this.holder = holder;
    }

    public ProblemsHolder getHolder() {
      return holder;
    }

    private void register(PsiElement element, LocalizeValue message) {
      holder.newProblem(message).range(element).highlightType(ProblemHighlightType.GENERIC_ERROR_OR_WARNING).create();
    }

    private static boolean isNot(@Nullable HclType type, HclType expected) {
      return type != null && !Objects.equals(type, expected) && !Objects.equals(type, Types.Any);
    }

    @Override
    public void visitILBinaryExpression(ILBinaryExpression operation) {
      ProgressIndicatorProvider.checkCanceled();
      if (ILExpressionBaseKt.getHCLHost(operation) == null) return;

      ILExpression left = operation.getLeftOperand();
      ILExpression right = operation.getRightOperand();
      if (right == null) return;

      HclType leftType = ExtensionsKt.getType(left);
      HclType rightType = ExtensionsKt.getType(right);

      IElementType elementType = operation.getNode().getElementType();
      if (HILTypes.ILBinaryNumericOnlyOperations.contains(elementType)) {
        if (leftType != null && isNot(leftType, Types.Number)) {
          register(left, HCLLocalize.hilOperationTypesMismatchInspectionNumberExpectedErrorMessage(leftType.getPresentableText()));
        }
        if (rightType != null && isNot(rightType, Types.Number)) {
          register(right, HCLLocalize.hilOperationTypesMismatchInspectionNumberExpectedErrorMessage(rightType.getPresentableText()));
        }
      }
      else if (elementType == HILElementTypes.IL_BINARY_EQUALITY_EXPRESSION) {
        return; // could compare anything with implicit 'toString' conversion. TODO: Add warning?
      }
      else if (HILTypes.ILBinaryBooleanOnlyOperations.contains(elementType)) {
        if (leftType != null && isNot(leftType, Types.Boolean)) {
          register(left, HCLLocalize.hilOperationTypesMismatchInspectionBooleanExpectedErrorMessage(leftType.getPresentableText()));
        }
        if (rightType != null && isNot(rightType, Types.Boolean)) {
          register(right, HCLLocalize.hilOperationTypesMismatchInspectionBooleanExpectedErrorMessage(rightType.getPresentableText()));
        }
      }
    }

    @Override
    public void visitILUnaryExpression(ILUnaryExpression operation) {
      ProgressIndicatorProvider.checkCanceled();
      if (ILExpressionBaseKt.getHCLHost(operation) == null) return;

      ILExpression operand = operation.getOperand();
      if (operand == null) return;
      IElementType sign = operation.getOperationSign();

      // Return if we cannot determine operands type
      HclType type = ExtensionsKt.getType(operand);
      if (type == null) return;

      if (sign == HILElementTypes.OP_PLUS || sign == HILElementTypes.OP_MINUS) {
        if (isNot(type, Types.Number)) {
          register(operand, HCLLocalize.hilOperationTypesMismatchInspectionNumberExpectedErrorMessage(type.getPresentableText()));
        }
      }
      else if (sign == HILElementTypes.OP_NOT) {
        if (isNot(type, Types.Boolean)) {
          register(operand, HCLLocalize.hilOperationTypesMismatchInspectionBooleanExpectedErrorMessage(type.getPresentableText()));
        }
      }
    }

    @Override
    public void visitILConditionalExpression(ILConditionalExpression operation) {
      ProgressIndicatorProvider.checkCanceled();
      if (ILExpressionBaseKt.getHCLHost(operation) == null) return;

      // First check condition
      ILExpression condition = operation.getCondition();
      HclType type = ExtensionsKt.getType(condition);
      if (Objects.equals(type, Types.Boolean)) {
        // Ok
      }
      else if (Objects.equals(type, Types.String)) {
        // Semi ok
        if (condition instanceof ILLiteralExpression literal && literal.getDoubleQuotedString() != null) {
          if (!GoUtil.isBoolean(literal.getUnquotedText())) {
            register(condition, HCLLocalize.hilOperationTypesMismatchInspectionBooleanOrStringExpectedErrorMessage());
          }
        }
      }
      else if (!Objects.equals(type, Types.Any)) {
        register(condition, HCLLocalize.hilOperationTypesMismatchInspectionBooleanOrStringExpectedErrorMessage());
      }

      ProgressIndicatorProvider.checkCanceled();

      // Then branches
      ILExpression left = operation.getThen();
      if (left == null) return;
      ILExpression right = operation.getOtherwise();
      if (right == null) return;

      // See TypeCachedValueProvider.doGetType(ILConditionalExpression) for details
      HclType l = ExtensionsKt.getType(left);
      HclType r = ExtensionsKt.getType(right);

      ProgressIndicatorProvider.checkCanceled();

      // There's some weird logic in HIL eval_test.go:
      // > // false expression is type-converted to match true expression
      // > // true expression is type-converted to match false expression if the true expression is string
      if (Objects.equals(l, r)) {
        // Ok
      }
      else if (l == null) {
        // Ok
      }
      else if (r == null) {
        // Ok
      }
      else if (Objects.equals(l, Types.Any) || Objects.equals(r, Types.Any)) {
        // Ok
      }
      else if (Objects.equals(l, Types.String)) {
        // Ok // Would be casted //TODO Check actual value
      }
      else if (Objects.equals(r, Types.String)) {
        // Ok // Would be casted //TODO Check actual value
      }
      else {
        register(operation, HCLLocalize.hilOperationTypesMismatchInspectionBothBranchesMustHaveSameTypeErrorMessage(l.getPresentableText(), r.getPresentableText()));
      }

      // TODO: Report if some branch has type Array or Map, they're forbidden for now
    }
  }

}
