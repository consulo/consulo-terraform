// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.search;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.ast.IElementType;
import consulo.language.ast.TokenSet;
import consulo.language.lexer.Lexer;
import consulo.language.psi.PsiFile;
import consulo.language.psi.search.IndexPatternBuilder;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.HCLParserDefinitionKt;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class HCLIndexPatternBuilder implements IndexPatternBuilder {
  @Override
  public @Nullable Lexer getIndexingLexer(PsiFile file) {
    return file instanceof HCLFile ? HCLParserDefinitionKt.createHclLexer() : null;
  }

  @Override
  public @Nullable TokenSet getCommentTokenSet(PsiFile file) {
    return file instanceof HCLFile ? HCLTokenTypes.HCL_COMMENTARIES : null;
  }

  @Override
  public int getCommentStartDelta(IElementType tokenType) {
    if (tokenType == HCLElementTypes.LINE_C_COMMENT) return 2;
    if (tokenType == HCLElementTypes.LINE_HASH_COMMENT) return 1;
    if (tokenType == HCLElementTypes.BLOCK_COMMENT) return 2;
    return 0;
  }

  @Override
  public int getCommentEndDelta(IElementType tokenType) {
    if (tokenType == HCLElementTypes.BLOCK_COMMENT) return 2;
    return 0;
  }
}
