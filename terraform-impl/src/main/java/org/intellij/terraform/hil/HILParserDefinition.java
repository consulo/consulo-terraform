// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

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
import org.intellij.terraform.hil.psi.ILPsiFile;

@ExtensionImpl
public class HILParserDefinition implements ParserDefinition {
  private static final IFileElementType FILE = new IFileElementType(HILLanguage.INSTANCE);

  @Override
  public Language getLanguage() {
    return HILLanguage.INSTANCE;
  }

  @Override
  public Lexer createLexer(LanguageVersion languageVersion) {
    return new HILLexer();
  }

  @Override
  public PsiParser createParser(LanguageVersion languageVersion) {
    return new HILParser();
  }

  @Override
  public IFileElementType getFileNodeType() {
    return FILE;
  }

  @Override
  public TokenSet getCommentTokens(LanguageVersion languageVersion) {
    return TokenSet.EMPTY;
  }

  @Override
  public TokenSet getStringLiteralElements(LanguageVersion languageVersion) {
    return HILTokenTypes.STRING_LITERALS;
  }

  @Override
  public PsiElement createElement(ASTNode node) {
    IElementType type = node.getElementType();
    if (type instanceof HILElementType) {
      return org.intellij.terraform.hil.psi.impl.HILElementTypesFactory.createElement(node);
    }
    if (type instanceof HILTokenType) {
      return org.intellij.terraform.hil.psi.impl.HILElementTypesFactory.createElement(node);
    }
    return new ASTWrapperPsiElement(node);
  }

  @Override
  public PsiFile createFile(FileViewProvider viewProvider) {
    return new ILPsiFile(viewProvider);
  }

  @Override
  public SpaceRequirements spaceExistenceTypeBetweenTokens(ASTNode left, ASTNode right) {
    return SpaceRequirements.MAY;
  }
}
