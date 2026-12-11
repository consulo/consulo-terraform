// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.document.util.TextRange;
import consulo.language.ast.ASTNode;
import consulo.language.psi.LiteralTextEscaper;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiLanguageInjectionHost;
import org.intellij.terraform.hcl.psi.HCLHeredocContent;
import org.intellij.terraform.hcl.psi.HCLHeredocContentManipulator;

@NullMarked
public abstract class HCLHeredocContentMixin extends HCLValueWithReferencesMixin implements PsiLanguageInjectionHost, HCLHeredocContent {
  public HCLHeredocContentMixin(ASTNode node) {
    super(node);
  }

  @Override
  public boolean isValidHost() {
    return true;
  }

  @Override
  public PsiLanguageInjectionHost updateText(String text) {
    return (PsiLanguageInjectionHost)new HCLHeredocContentManipulator().handleContentChange(this, text);
  }

  @Override
  public LiteralTextEscaper<? extends PsiLanguageInjectionHost> createLiteralTextEscaper() {
    return new LiteralTextEscaper<HCLHeredocContentMixin>(this) {
      @Override
      public boolean isOneLine() {
        return false;
      }

      @Override
      public boolean decode(TextRange rangeInsideHost, StringBuilder outChars) {
        outChars.append(rangeInsideHost.subSequence(myHost.getText()));
        return true;
      }

      @Override
      public int getOffsetInHost(int offsetInDecoded, TextRange rangeInsideHost) {
        int offset = offsetInDecoded + rangeInsideHost.getStartOffset();
        if (offset < rangeInsideHost.getStartOffset()) {
          return -1;
        }
        if (offset > rangeInsideHost.getEndOffset()) {
          return -1;
        }
        return offset;
      }

      @Override
      public TextRange getRelevantTextRange() {
        return myHost.getInnerRange();
      }
    };
  }

  public TextRange getInnerRange() {
    if (this.getTextLength() == 0) return TextRange.EMPTY_RANGE;
    // Everything except last EOL
    PsiElement lastChild = this.getLastChild();
    if (lastChild != null) {
      return TextRange.create(0, lastChild.getStartOffsetInParent());
    }
    return TextRange.from(0, this.getTextLength());
  }
}
