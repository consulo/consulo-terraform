// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.formatter;

import consulo.annotation.component.ExtensionImpl;
import consulo.document.util.TextRange;
import consulo.language.Language;
import consulo.language.ast.ASTNode;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.CommonCodeStyleSettings;
import consulo.language.codeStyle.FormattingContext;
import consulo.language.codeStyle.FormattingModel;
import consulo.language.codeStyle.FormattingModelBuilder;
import consulo.language.codeStyle.FormattingModelProvider;
import consulo.language.codeStyle.Indent;
import consulo.language.codeStyle.SpacingBuilder;
import consulo.language.psi.PsiFile;
import org.intellij.terraform.hcl.HCLLanguage;
import org.jspecify.annotations.Nullable;

import static org.intellij.terraform.hcl.HCLElementTypes.*;

@ExtensionImpl
public class HCLFormattingBuilderModel implements FormattingModelBuilder {
  private final Language language;

  public HCLFormattingBuilderModel() {
    this(HCLLanguage.INSTANCE);
  }

  protected HCLFormattingBuilderModel(Language language) {
    this.language = language;
  }

  @Override
  public Language getLanguage() {
    return language;
  }

  @Override
  public FormattingModel createModel(FormattingContext formattingContext) {
    CodeStyleSettings settings = formattingContext.getCodeStyleSettings();
    SpacingBuilder builder = createSpacingBuilder(settings);
    HCLBlock block = new HCLBlock(null, formattingContext.getNode(), null, null, builder, Indent.getNoneIndent(),
                                  settings.getCustomSettings(HclCodeStyleSettings.class));

    return FormattingModelProvider.createFormattingModelForPsiFile(formattingContext.getContainingFile(), block, settings);
  }

  private SpacingBuilder createSpacingBuilder(CodeStyleSettings settings) {
    CommonCodeStyleSettings commonSettings = settings.getCommonSettings(language);

    int spacesBeforeComma = commonSettings.SPACE_BEFORE_COMMA ? 1 : 0;
    int spacesAroundAssignment = commonSettings.SPACE_AROUND_ASSIGNMENT_OPERATORS ? 1 : 0;

    return new SpacingBuilder(settings, language)
      .after(HEREDOC_LITERAL).lineBreakInCode()
      .before(EQUALS).spacing(spacesAroundAssignment, spacesAroundAssignment, 0, false, 0)
      .after(EQUALS).spacing(spacesAroundAssignment, spacesAroundAssignment, 0, false, 0)
      .afterInside(IDENTIFIER, BLOCK).spaces(1)
      .afterInside(STRING_LITERAL, BLOCK).spaces(1)
      .between(L_CURLY, R_CURLY).none()
      .withinPairInside(L_CURLY, R_CURLY, OBJECT)
      .parentDependentLFSpacing(1, 0, commonSettings.KEEP_LINE_BREAKS, commonSettings.KEEP_BLANK_LINES_IN_CODE)
      .withinPairInside(L_CURLY, R_CURLY, BLOCK_OBJECT)
      .parentDependentLFSpacing(1, 0, commonSettings.KEEP_LINE_BREAKS, commonSettings.KEEP_BLANK_LINES_IN_CODE)
      .withinPair(L_BRACKET, R_BRACKET).spaceIf(commonSettings.SPACE_WITHIN_BRACKETS, true)
      .withinPair(L_CURLY, R_CURLY).spaceIf(commonSettings.SPACE_WITHIN_BRACES, true)
      .before(COMMA).spacing(spacesBeforeComma, spacesBeforeComma, 0, false, 0)
      .after(COMMA).spaceIf(commonSettings.SPACE_AFTER_COMMA)
      .before(OP_COLON).spaceIf(commonSettings.SPACE_BEFORE_COLON)
      .after(OP_COLON).spaceIf(commonSettings.SPACE_AFTER_COLON)
      .after(BLOCK).lineBreakInCode()
      .before(PARAMETER_LIST).none()
      .before(OP_ELLIPSIS).none()
      .before(OP_DOT).none()
      .after(OP_DOT).none()
      .after(OP_NOT).none()
      .around(L_CURLY).spaces(1)
      .around(R_CURLY).spaces(1)
      .around(OP_MAPPING).spaces(1)
      .withinPair(L_PAREN, R_PAREN).none()
      .around(OP_QUEST).spaces(1);
  }

  @Override
  public @Nullable TextRange getRangeAffectingIndent(PsiFile file, int offset, ASTNode elementAtOffset) {
    return null;
  }
}
