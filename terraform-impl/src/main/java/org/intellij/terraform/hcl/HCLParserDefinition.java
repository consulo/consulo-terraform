// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl;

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
import org.intellij.terraform.hcl.psi.impl.HCLElementTypesFactory;
import org.intellij.terraform.hcl.psi.impl.HCLFileImpl;

@ExtensionImpl
public class HCLParserDefinition implements ParserDefinition {
  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }

  @Override
  public Lexer createLexer(LanguageVersion languageVersion) {
    return HCLParserDefinitionKt.createHclLexer();
  }

  @Override
  public PsiParser createParser(LanguageVersion languageVersion) {
    return new HCLParser();
  }

  @Override
  public IFileElementType getFileNodeType() {
    return HCLParserDefinitionKt.getFILE();
  }

  @Override
  public TokenSet getCommentTokens(LanguageVersion languageVersion) {
    return HCLTokenTypes.HCL_COMMENTARIES;
  }

  @Override
  public TokenSet getStringLiteralElements(LanguageVersion languageVersion) {
    return HCLTokenTypes.STRING_LITERALS;
  }

  @Override
  public PsiElement createElement(ASTNode node) {
    IElementType type = node.getElementType();
    if (type instanceof HCLElementType) {
      return HCLElementTypesFactory.createElement(node);
    }
    return new ASTWrapperPsiElement(node);
  }

  @Override
  public PsiFile createFile(FileViewProvider fileViewProvider) {
    return new HCLFileImpl(fileViewProvider, HCLLanguage.INSTANCE);
  }

  @Override
  public SpaceRequirements spaceExistenceTypeBetweenTokens(ASTNode left, ASTNode right) {
    if (left != null && HCLTokenTypes.HCL_LINE_COMMENTS.contains(left.getElementType())) return SpaceRequirements.MUST_LINE_BREAK;
    return SpaceRequirements.MAY;
  }
}
