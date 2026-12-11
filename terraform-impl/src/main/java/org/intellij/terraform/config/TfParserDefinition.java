// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.ast.IFileElementType;
import consulo.language.file.FileViewProvider;
import consulo.language.lexer.Lexer;
import consulo.language.psi.PsiFile;
import consulo.language.version.LanguageVersion;
import org.intellij.terraform.hcl.HCLCapability;
import org.intellij.terraform.hcl.HCLLexer;
import org.intellij.terraform.hcl.HCLParserDefinition;
import org.intellij.terraform.hcl.psi.impl.HCLFileImpl;

import java.util.EnumSet;

@ExtensionImpl
public class TfParserDefinition extends HCLParserDefinition {
  public static final IFileElementType FILE = new IFileElementType(TerraformLanguage.INSTANCE);

  public static HCLLexer createLexer() {
    return new HCLLexer(EnumSet.of(HCLCapability.INTERPOLATION_LANGUAGE));
  }

  // TODO: Add special parser with psi elements in terms of Terraform (resource, provider, etc)

  @Override
  public Language getLanguage() {
    return TerraformLanguage.INSTANCE;
  }

  @Override
  public Lexer createLexer(LanguageVersion languageVersion) {
    return createLexer();
  }

  @Override
  public IFileElementType getFileNodeType() {
    return FILE;
  }

  @Override
  public PsiFile createFile(FileViewProvider fileViewProvider) {
    return new HCLFileImpl(fileViewProvider, TerraformLanguage.INSTANCE);
  }
}
