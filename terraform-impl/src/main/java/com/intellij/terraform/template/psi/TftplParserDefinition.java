// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.psi;

import com.intellij.terraform.template.lexer.TerraformTemplateLexer;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.language.ast.IFileElementType;
import consulo.language.ast.TokenSet;
import consulo.language.file.FileViewProvider;
import consulo.language.impl.psi.ASTWrapperPsiElement;
import consulo.language.lexer.Lexer;
import consulo.language.parser.ParserDefinition;
import consulo.language.parser.PsiParser;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.version.LanguageVersion;
import org.intellij.terraform.hil.HILElementType;
import org.intellij.terraform.hil.HILElementTypes;
import org.intellij.terraform.hil.HILTokenType;
import org.intellij.terraform.hil.psi.template.TftplLanguage;
import org.intellij.terraform.hil.psi.template.TftplTokenTypes;

@ExtensionImpl
public class TftplParserDefinition implements ParserDefinition {
  private static final IFileElementType TFTPL_FILE = new IFileElementType("TFTPL_FILE", TftplLanguage.INSTANCE);

  @Override
  public Language getLanguage() {
    return TftplLanguage.INSTANCE;
  }

  @Override
  public Lexer createLexer(LanguageVersion languageVersion) {
    return new TerraformTemplateLexer();
  }

  @Override
  public PsiParser createParser(LanguageVersion languageVersion) {
    return new TftplHilBasedParser();
  }

  @Override
  public IFileElementType getFileNodeType() {
    return TFTPL_FILE;
  }

  @Override
  public TokenSet getCommentTokens(LanguageVersion languageVersion) {
    return TokenSet.EMPTY;
  }

  @Override
  public TokenSet getStringLiteralElements(LanguageVersion languageVersion) {
    return TokenSet.EMPTY;
  }

  @Override
  public PsiFile createFile(FileViewProvider viewProvider) {
    return new TftplFile(viewProvider);
  }

  @Override
  @RequiredReadAction
  public PsiElement createElement(ASTNode node) {
    IElementType elementType = node.getElementType();
    if (elementType == TftplTokenTypes.DATA_LANGUAGE_TOKEN_UNPARSED) {
      return new TftplDataLanguageSegmentImpl(node);
    }
    else if (elementType instanceof HILElementType || elementType instanceof HILTokenType) {
      return org.intellij.terraform.hil.psi.impl.HILElementTypesFactory.createElement(node);
    }
    else {
      return new ASTWrapperPsiElement(node);
    }
  }
}
