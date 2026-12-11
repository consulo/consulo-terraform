// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.document.util.TextRange;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import consulo.util.lang.Pair;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.codeinsight.AddClosingQuoteQuickFix;
import org.intellij.terraform.hcl.codeinsight.ReplaceToDoubleQuoteQuickFix;
import org.intellij.terraform.hcl.codeinsight.UnwrapHCLStringQuickFix;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLNumberLiteral;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.jspecify.annotations.Nullable;

import java.util.regex.Pattern;

@ExtensionImpl
public class HCLLiteralValidnessInspection extends LocalInspectionTool {
  // TODO: Check HCL supported escapes
  private static final String COMMON_REGEX = "[\\\\abfntrv]|([0-7]{3})|(X[0-9a-fA-F]{2})|(u[0-9a-fA-F]{4})|(U[0-9a-fA-F]{8})";
  private static final Pattern DQS_VALID_ESCAPE = Pattern.compile("\\\\(\"|" + COMMON_REGEX + ")");
  private static final Pattern SQS_VALID_ESCAPE = Pattern.compile("\\\\('|" + COMMON_REGEX + ")");

  // TODO: AFAIK that should be handled by lexer/parser
  private static final Pattern VALID_NUMBER_LITERAL =
    Pattern.compile("-?(0x)?([0-9])\\d*(\\.\\d+)?([e][+-]?\\d+)?([kmgb][b]?)?", Pattern.CASE_INSENSITIVE);
  private static final Pattern VALID_HEX_NUMBER_LITERAL = Pattern.compile("-?(0x)?([0-9a-f])+", Pattern.CASE_INSENSITIVE);

  @Override
  public String getID() {
    return "LiteralValidness";
  }

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return UtilKt.isTfOrTofuPsiFile(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return new StringLiteralVisitor(holder);
  }

  public class StringLiteralVisitor extends HCLElementVisitor {
    private final ProblemsHolder holder;

    public StringLiteralVisitor(ProblemsHolder holder) {
      this.holder = holder;
    }

    public ProblemsHolder getHolder() {
      return holder;
    }

    @Override
    @RequiredReadAction
    public void visitStringLiteral(HCLStringLiteral element) {
      String text = HCLPsiUtil.getElementTextWithoutHostEscaping(element);
      int length = text.length();

      // Check that string literal is closed properly
      if (length <= 1 || text.charAt(0) != text.charAt(length - 1) || HCLPsiUtil.isEscapedChar(text, length - 1)) {
        holder.newProblem(HCLLocalize.hclLiteralInspectionMissingClosingQuote())
          .range(element)
          .highlightType(ProblemHighlightType.ERROR)
          .withFix(new AddClosingQuoteQuickFix(element))
          .create();
      }

      Pattern pattern = switch (element.getQuoteSymbol()) {
        case '\'' -> SQS_VALID_ESCAPE;
        case '"' -> DQS_VALID_ESCAPE;
        // Assume default string
        default -> DQS_VALID_ESCAPE;
      };

      int elementOffset = element.getNode().getStartOffset();
      for (Pair<TextRange, String> fragment : element.getTextFragments()) {
        String fragmentText = fragment.getSecond();
        if (fragmentText.length() > 1 && fragmentText.charAt(0) == '\\' && !pattern.matcher(fragmentText).matches()) {
          TextRange shifted = fragment.getFirst().shiftRight(elementOffset);
          char c = fragmentText.charAt(1);
          LocalizeValue errText;
          if (c >= '0' && c <= '7') {
            errText = HCLLocalize.hclLiteralInspectionIllegalOctalEscapeSequence();
          }
          else if (c == 'X') {
            errText = HCLLocalize.hclLiteralInspectionIllegalHexEscapeSequence();
          }
          else if (c == 'u' || c == 'U') {
            errText = HCLLocalize.hclLiteralInspectionIllegalUnicodeEscapeSequence();
          }
          else {
            errText = HCLLocalize.hclLiteralInspectionIllegalEscapeSequence();
          }

          holder.newProblem(errText).range(element, shifted).create();
        }
      }
      // HCL2/TF0.12 compliance
      if (HCLPsiUtil.isPartOfPropertyKey(element) || HCLPsiUtil.isBlockNameElement(element, 0)) {
        if (ExtensionsKt.getTerraformModule(element).isHCL2Supported()) {
          // see test-data/terraform/annotator/HCL2StringKeys.hcl for details of if case
          if (!HCLPsiUtil.isUnderPropertyUnderPropertyWithObjectValue(element)
              && !HCLPsiUtil.isUnderPropertyUnderPropertyWithObjectValueAndArray(element)
              && !HCLPsiUtil.isUnderPropertyInsideObjectArgument(element)
              && !HCLPsiUtil.isUnderPropertyInsideObjectConditionalExpression(element)) {
            holder.newProblem(HCLLocalize.hclLiteralInspectionArgumentNamesMustNotBeQuoted())
              .range(element)
              .highlightType(ProblemHighlightType.ERROR)
              .withFix(new UnwrapHCLStringQuickFix(element))
              .create();
          }
        }
      }

      if (element.getQuoteSymbol() == '\'') {
        holder.newProblem(HCLLocalize.hclLiteralInspectionInvalidQuotes())
          .range(element)
          .highlightType(ProblemHighlightType.ERROR)
          .withFix(new ReplaceToDoubleQuoteQuickFix(element))
          .create();
      }
    }

    @Override
    @RequiredReadAction
    public void visitNumberLiteral(HCLNumberLiteral element) {
      String text = HCLPsiUtil.getElementTextWithoutHostEscaping(element);
      if (!VALID_NUMBER_LITERAL.matcher(text).matches() && !VALID_HEX_NUMBER_LITERAL.matcher(text).matches()) {
        holder.newProblem(HCLLocalize.hclLiteralInspectionIllegalNumberLiteral())
          .range(element)
          .highlightType(ProblemHighlightType.ERROR)
          .create();
      }
    }
  }

  @Override
  public String getShortName() {
    return "HCLLiteralValidness";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.hclLiteralInspectionDisplayName();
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

  @Override
  public @Nullable Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
