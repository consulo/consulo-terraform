// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.language.ast.IElementType;
import consulo.language.ast.TokenSet;
import consulo.language.impl.parser.GeneratedParserUtilBase;
import consulo.language.parser.PsiBuilder;
import consulo.language.parser.PsiParser;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.hil.HILTokenTypes;
import org.intellij.terraform.hil.psi.template.HilTemplatingAwarePsiBuilder;
import org.jspecify.annotations.Nullable;

import static consulo.language.ast.TokenType.WHITE_SPACE;
import static org.intellij.terraform.hil.HILElementTypes.R_CURLY;
import static org.intellij.terraform.hil.psi.template.TftplTokenTypes.DATA_LANGUAGE_TOKEN_UNPARSED;

public class HILParserUtil extends GeneratedParserUtilBase {
  @SuppressWarnings("MethodOverridesStaticMethodOfSuperclass")
  public static PsiBuilder adapt_builder_(IElementType root, PsiBuilder builder, PsiParser parser, TokenSet @Nullable [] extendsSets) {
    ErrorState state = new ErrorState();
    ErrorState.initState(state, builder, root, extendsSets);
    return new HilTemplatingAwarePsiBuilder(builder, state, parser);
  }

  public static boolean isTemplatingSupported(PsiBuilder builder, int level) {
    return builder instanceof HilTemplatingAwarePsiBuilder templatingAwareBuilder && templatingAwareBuilder.isTemplatingSupported();
  }

  public static boolean parseDataLanguageToken(PsiBuilder builder, int level) {
    if (!isDataLanguageToken(builder, level)) {
      return false;
    }

    PsiBuilder.Marker marker = builder.mark();
    while (isDataLanguageToken(builder, level)) {
      builder.advanceLexer();
    }

    marker.done(DATA_LANGUAGE_TOKEN_UNPARSED);
    return true;
  }

  public static boolean isDataLanguageToken(PsiBuilder builder, int level) {
    return DATA_LANGUAGE_TOKEN_UNPARSED.equals(builder.getTokenType());
  }

  public static boolean templateBlockRecoveryUntil(PsiBuilder builder, int level, IElementType stopTokenType) {
    if (!(builder instanceof HilTemplatingAwarePsiBuilder hilBuilder)) return true;

    // process incomplete branches
    if (HILTokenTypes.IL_CONTROL_STRUCTURE_START_KEYWORDS.contains(builder.getTokenType())) return false;
    if (HILTokenTypes.IL_CONTROL_STRUCTURE_END_KEYWORDS.contains(builder.getTokenType()) &&
        hilBuilder.isControlStructureTokenExpected(builder.getTokenType())) {
      return false;
    }

    // process empty tags
    if (lookupClosingBrace(builder)) return true;

    // process invalid tags
    return recoverToToken(builder, stopTokenType);
  }

  private static boolean recoverToToken(PsiBuilder builder, IElementType stopTokenType) {
    PsiBuilder.Marker marker = null;
    boolean errorAlreadyReported = false;
    IElementType reportedTokenType = null;
    while (!builder.eof() && builder.getTokenType() != stopTokenType) {
      if (!errorAlreadyReported) {
        marker = builder.mark();
        reportedTokenType = builder.getTokenType();
        builder.advanceLexer();
        errorAlreadyReported = true;
      }
      else {
        builder.advanceLexer();
      }
    }
    if (marker != null && reportedTokenType != null) {
      marker.error(HCLLocalize.parsingErrorRecoverToToken(stopTokenType.toString(), reportedTokenType.toString()));
    }

    return true;
  }

  private static boolean lookupClosingBrace(PsiBuilder builder) {
    int index = 0;
    while (builder.rawLookup(index) == WHITE_SPACE) {
      index++;
    }
    boolean isEmptyTagWithOnlySpacesInside = builder.rawLookup(index) == R_CURLY;
    if (isEmptyTagWithOnlySpacesInside) {
      // PsiBuilder has no rawAdvanceLexer(int) here: the skipped raw tokens are whitespaces only,
      // so querying the current token makes the builder skip them and stay at the closing brace
      builder.getTokenType();
      builder.mark().error(HCLLocalize.parsingErrorEmptyTagsNotAllowed());
    }
    return isEmptyTagWithOnlySpacesInside;
  }

  public static boolean expectForEnd(PsiBuilder builder, int level) {
    if (builder instanceof HilTemplatingAwarePsiBuilder hilBuilder) {
      hilBuilder.expectForEnd();
    }
    return true;
  }

  public static boolean expectIfEnd(PsiBuilder builder, int level) {
    if (builder instanceof HilTemplatingAwarePsiBuilder hilBuilder) {
      hilBuilder.expectIfEnd();
    }
    return true;
  }

  public static boolean removeForEndExpectation(PsiBuilder builder, int level) {
    if (builder instanceof HilTemplatingAwarePsiBuilder hilBuilder) {
      hilBuilder.removeForEndExpectation();
    }
    return true;
  }

  public static boolean removeIfEndExpectation(PsiBuilder builder, int level) {
    if (builder instanceof HilTemplatingAwarePsiBuilder hilBuilder) {
      hilBuilder.removeIfEndExpectation();
    }
    return true;
  }
}
