// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.highlight.SyntaxHighlighter;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.hcl.HCLSyntaxHighlighter;
import org.intellij.terraform.hcl.HCLSyntaxHighlighterFactory;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class TfSyntaxHighlighterFactory extends HCLSyntaxHighlighterFactory {
  @Override
  public SyntaxHighlighter getSyntaxHighlighter(@Nullable Project project, @Nullable VirtualFile virtualFile) {
    return new HCLSyntaxHighlighter(TfParserDefinition.createLexer());
  }

  @Override
  public Language getLanguage() {
    return TerraformLanguage.INSTANCE;
  }
}
