// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.codeinsight;

import consulo.language.pattern.PatternCondition;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.psi.PsiElement;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.hcl.patterns.HCLPatterns;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLProperty;

import java.util.List;

import static consulo.language.pattern.PlatformPatterns.psiElement;

public final class HclKeywordsCompletionProviderKt {
  private HclKeywordsCompletionProviderKt() {
  }

  public static final PsiElementPattern.Capture<PsiElement> AfterCommaOrBracketPattern = psiElement().afterLeaf(",", "[")
    .withSuperParent(2, HCLArray.class)
    .withSuperParent(3, HCLPatterns.Property.with(
      new PatternCondition<HCLProperty>("Array except 'depends_on'") {
        @Override
        public boolean accepts(HCLProperty t, ProcessingContext context) {
          return !"depends_on".equals(t.getName());
        }
      })
    );

  static final List<String> Keywords = List.of("null", "true", "false");
}
