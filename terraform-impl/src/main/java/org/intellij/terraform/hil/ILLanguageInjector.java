// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

import consulo.annotation.component.ExtensionImpl;
import consulo.document.util.TextRange;
import consulo.language.ast.IElementType;
import consulo.language.inject.InjectedLanguagePlaces;
import consulo.language.inject.LanguageInjector;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiLanguageInjectionHost;
import consulo.util.lang.Pair;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLHeredocContent;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.impl.HCLPsiImplUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.intellij.terraform.hil.HILElementTypes.*;

@ExtensionImpl
public class ILLanguageInjector implements LanguageInjector {
  @Override
  public void injectLanguages(PsiLanguageInjectionHost host, InjectedLanguagePlaces places) {
    getLanguagesToInject(host, places);
  }

  public enum Type {
    INTERPOLATION("${"),
    TEMPLATE("%{"),
    ANY("${", "%{"),

    ;

    private final Set<String> prefixes;

    Type(String... prefixes) {
      this.prefixes = Set.of(prefixes);
    }

    public Set<String> getPrefixes() {
      return prefixes;
    }

    private boolean anyContainedIn(String text) {
      for (String prefix : prefixes) {
        if (text.contains(prefix)) return true;
      }
      return false;
    }

    private boolean anyIsPrefixOf(String text) {
      for (String prefix : prefixes) {
        if (text.startsWith(prefix)) return true;
      }
      return false;
    }
  }

  public static void getLanguagesToInject(PsiLanguageInjectionHost host, InjectedLanguagePlaces places) {
    getLanguagesToInject(host, places, Type.ANY);
  }

  public static void getLanguagesToInject(PsiLanguageInjectionHost host, InjectedLanguagePlaces places, Type type) {
    if (!(host instanceof HCLStringLiteral) && !(host instanceof HCLHeredocContent)) return;

    PsiFile file = host.getContainingFile();
    if (!(file instanceof HCLFile hclFile) || !hclFile.isInterpolationsAllowed()) return;
    // Restrict interpolations in .tfvars files // TODO: This file shouldn't know about .tfvars here
    if (TfPsiPatterns.TerraformVariablesFile.accepts(file)) return;
    if (host instanceof HCLStringLiteral literal) {
      getStringLiteralInjections(literal, places, type);
      return;
    }
    if (host instanceof HCLHeredocContent content) {
      getHCLHeredocContentInjections(content, places, type);
    }
  }

  public static void getStringLiteralInjections(HCLStringLiteral host, InjectedLanguagePlaces places) {
    getStringLiteralInjections(host, places, Type.ANY);
  }

  public static void getStringLiteralInjections(HCLStringLiteral host, InjectedLanguagePlaces places, Type type) {
    if (!host.textContains('{')) return;

    String text = host.getText();
    if (!type.anyContainedIn(text)) return; // TODO: Consider removing check

    for (Pair<TextRange, String> pair : host.getTextFragments()) {
      String fragment = pair.getSecond();
      if (!type.anyIsPrefixOf(fragment)) continue;
      List<TextRange> ranges = getILRangesInText(fragment, type);
      for (TextRange range : ranges) {
        TextRange rng = range.shiftRight(pair.getFirst().getStartOffset());
        places.addPlace(HILLanguage.INSTANCE, rng, null, null);
      }
    }
  }

  public static void getHCLHeredocContentInjections(HCLHeredocContent host, InjectedLanguagePlaces places) {
    getHCLHeredocContentInjections(host, places, Type.ANY);
  }

  public static void getHCLHeredocContentInjections(HCLHeredocContent host, InjectedLanguagePlaces places, Type type) {
    if (host.getLinesCount() == 0) return;
    List<String> lines = HCLPsiImplUtils.getLinesInternal(host);
    if (lines.isEmpty()) return;
    if (!type.anyContainedIn(host.getText())) return; // TODO: Consider removing check

    for (Pair<TextRange, String> pair : host.getTextFragments()) {
      String fragment = pair.getSecond();
      if (!type.anyIsPrefixOf(fragment)) continue;
      List<TextRange> ranges = getILRangesInText(fragment, type);
      for (TextRange range : ranges) {
        TextRange rng = range.shiftRight(pair.getFirst().getStartOffset());
        places.addPlace(HILLanguage.INSTANCE, rng, null, null);
      }
    }
  }

  public static ArrayList<TextRange> getILRangesInText(String text) {
    return getILRangesInText(text, Type.ANY);
  }

  public static ArrayList<TextRange> getILRangesInText(String text, Type interpolationType) {
    if (!interpolationType.anyContainedIn(text)) return new ArrayList<>();

    int skip = findInterpolationStart(text, interpolationType);
    if (skip == -1) return new ArrayList<>();

    ArrayList<TextRange> ranges = new ArrayList<>();
    out:
    while (true) {
      if (skip >= text.length()) break;

      HILLexer lexer = new HILLexer();
      lexer.start(text, skip, text.length());
      // stack: push/pop at the end, index 0 is the deepest element
      List<Integer> stack = new ArrayList<>(4);
      while (true) {
        IElementType tokenType = lexer.getTokenType();
        if (tokenType == INTERPOLATION_START || tokenType == TEMPLATE_START) {
          stack.add(lexer.getTokenStart());
        }
        else if (tokenType == L_CURLY) {
          stack.add(-1);
        }
        else if (tokenType == R_CURLY) {
          if (stack.isEmpty()) {
            // Incorrect state, probably just '}' in text retry from current position.
            skip = lexer.getTokenStart() + 1;
            continue out;
          }
          int start = stack.remove(stack.size() - 1);
          if (start != -1 && getDeepestNonNegative(stack) == -1) {
            // No more interpolations in stack, only curly braces
            ranges.add(new TextRange(start, lexer.getTokenEnd()));
            skip = lexer.getTokenEnd();
            continue out;
          }
        }
        else if (tokenType == null) {
          if (lexer.getTokenEnd() >= text.length()) {
            // Real end of string
            // Maybe non finished interpolation
            int start = getDeepestNonNegative(stack);
            if (start != -1) {
              ranges.add(new TextRange(start, Math.min(lexer.getTokenEnd(), text.length())));
            }
            break out;
          }
          else {
            // Non-parsable, probably not IL, retry from current position.
            skip = lexer.getTokenStart() + 1;
            continue out;
          }
        }
        else {
          if (stack.isEmpty()) {
            // Non-parsable, probably not IL, retry from current position.
            skip = lexer.getTokenStart() + 1;
            continue out;
          }
        }
        lexer.advance();
      }
    }
    return ranges;
  }

  private static int getDeepestNonNegative(List<Integer> stack) {
    for (int element : stack) {
      if (element >= 0) return element;
    }
    return -1;
  }

  private static int findInterpolationStart(String text, Type type) {
    int index = -1;
    do {
      index = indexOfAny(text, type.getPrefixes(), index + 1);
    }
    while (index > 0 && text.charAt(index - 1) == text.charAt(index));
    return index;
  }

  private static int indexOfAny(String text, Set<String> strings, int startIndex) {
    int result = -1;
    for (String s : strings) {
      int idx = text.indexOf(s, Math.max(startIndex, 0));
      if (idx >= 0 && (result == -1 || idx < result)) {
        result = idx;
      }
    }
    return result;
  }
}
