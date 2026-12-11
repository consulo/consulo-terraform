// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.highlight.SyntaxHighlighter;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.hil.HILSyntaxHighlighterFactory;
import org.intellij.terraform.hil.psi.template.TftplLanguage;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class TftplSyntaxHighlightingFactory extends HILSyntaxHighlighterFactory {
  @Override
  public SyntaxHighlighter getSyntaxHighlighter(@Nullable Project project, @Nullable VirtualFile virtualFile) {
    return new TerraformTemplateSyntaxHighlighter();
  }

  @Override
  public Language getLanguage() {
    return TftplLanguage.INSTANCE;
  }
}
