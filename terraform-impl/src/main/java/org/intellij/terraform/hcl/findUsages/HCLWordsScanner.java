// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.findUsages;

import consulo.language.ast.TokenSet;
import consulo.language.cacheBuilder.DefaultWordsScanner;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.HCLLexer;
import org.intellij.terraform.hcl.HCLTokenTypes;

public class HCLWordsScanner extends DefaultWordsScanner {
  public HCLWordsScanner(HCLLexer lexer) {
    super(lexer, TokenSet.create(HCLElementTypes.IDENTIFIER), HCLTokenTypes.HCL_COMMENTARIES, HCLTokenTypes.HCL_LITERALS);
    setMayHaveFileRefsInLiterals(true);
  }
}
