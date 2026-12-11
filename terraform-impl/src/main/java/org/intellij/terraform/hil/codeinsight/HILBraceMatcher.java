// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.codeinsight;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.BracePair;
import consulo.language.Language;
import consulo.language.PairedBraceMatcher;
import consulo.language.ast.IElementType;
import consulo.language.psi.PsiFile;
import org.intellij.terraform.hil.HILLanguage;
import org.jspecify.annotations.Nullable;

import static org.intellij.terraform.hil.HILElementTypes.*;

@ExtensionImpl
public class HILBraceMatcher implements PairedBraceMatcher {
  private static final BracePair[] BRACE_PAIRS = {
    new BracePair(INTERPOLATION_START, R_CURLY, true),
    new BracePair(TEMPLATE_START, R_CURLY, true),
    new BracePair(L_CURLY, R_CURLY, true),
    new BracePair(L_PAREN, R_PAREN, true),
    new BracePair(L_BRACKET, R_BRACKET, true)
  };

  @Override
  public int getCodeConstructStart(PsiFile file, int openingBraceOffset) {
    return openingBraceOffset;
  }

  @Override
  public boolean isPairedBracesAllowedBeforeType(IElementType lbraceType, @Nullable IElementType contextType) {
    return true;
  }

  @Override
  public BracePair[] getPairs() {
    return BRACE_PAIRS;
  }

  @Override
  public Language getLanguage() {
    return HILLanguage.INSTANCE;
  }
}
