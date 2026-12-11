// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.spellchecker;

import consulo.annotation.access.RequiredReadAction;
import consulo.document.util.TextRange;
import consulo.language.psi.PsiElement;
import consulo.language.spellcheker.tokenizer.TokenConsumer;
import consulo.language.spellcheker.tokenizer.Tokenizer;
import consulo.language.spellcheker.tokenizer.splitter.PlainTextTokenSplitter;
import consulo.util.lang.Pair;
import org.intellij.terraform.hcl.psi.HCLHeredocContent;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;

import java.util.List;
import java.util.Set;

public final class TfSpellcheckingUtil {
  public static final Set<String> RootBlocksWithChangeableName = Set.of("output", "variable", "module", "resource", "data");

  public static final Tokenizer<HCLStringLiteral> StringLiteralTokenizer = new Tokenizer<>() {
    @Override
    @RequiredReadAction
    public void tokenize(HCLStringLiteral element, TokenConsumer consumer) {
      handleTokenizing(element, element.getTextFragments(), consumer);
    }
  };

  public static final Tokenizer<HCLHeredocContent> HeredocContentTokenizer = new Tokenizer<>() {
    @Override
    @RequiredReadAction
    public void tokenize(HCLHeredocContent element, TokenConsumer consumer) {
      handleTokenizing(element, element.getTextFragments(), consumer);
    }
  };

  @RequiredReadAction
  private static void handleTokenizing(PsiElement element, List<Pair<TextRange, String>> textFragments, TokenConsumer consumer) {
    PlainTextTokenSplitter textSplitter = PlainTextTokenSplitter.getInstance();
    for (Pair<TextRange, String> fragment : textFragments) {
      TextRange fragmentRange = fragment.getFirst();
      String escaped = fragment.getSecond();
      // Fragment without escaping, also not a broken escape sequence or a unicode code point
      if (escaped.length() == fragmentRange.getLength() && !escaped.startsWith("\\")) {
        consumer.consumeToken(element, escaped, false, fragmentRange.getStartOffset(), TextRange.allOf(escaped), textSplitter);
      }
    }
  }

  private TfSpellcheckingUtil() {
  }
}
