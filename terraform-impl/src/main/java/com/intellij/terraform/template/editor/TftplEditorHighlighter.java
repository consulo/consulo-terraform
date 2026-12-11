// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import consulo.colorScheme.EditorColorsScheme;
import consulo.language.Language;
import consulo.language.editor.highlight.LayerDescriptor;
import consulo.language.editor.highlight.LayeredLexerEditorHighlighter;
import consulo.language.editor.highlight.SyntaxHighlighter;
import consulo.language.editor.highlight.SyntaxHighlighterFactory;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.hil.psi.template.TftplLanguage;
import org.intellij.terraform.hil.psi.template.TftplTokenTypes;
import org.jspecify.annotations.Nullable;

public class TftplEditorHighlighter extends LayeredLexerEditorHighlighter {
  public TftplEditorHighlighter(@Nullable Project project,
                                @Nullable VirtualFile file,
                                EditorColorsScheme colors,
                                Language inferredDataLanguage) {
    super(SyntaxHighlighterFactory.getSyntaxHighlighter(TftplLanguage.INSTANCE, project, file), colors);

    SyntaxHighlighter outerHighlighter = SyntaxHighlighterFactory.getSyntaxHighlighter(inferredDataLanguage, project, file);
    if (outerHighlighter != null) {
      registerLayer(
        TftplTokenTypes.DATA_LANGUAGE_TOKEN_UNPARSED,
        new LayerDescriptor(outerHighlighter, "")
      );
    }
  }
}
