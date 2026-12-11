// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import com.intellij.terraform.template.TftplFileType;
import com.intellij.terraform.template.TftplFileViewProviderKt;
import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.EditorHighlighter;
import consulo.colorScheme.EditorColorsScheme;
import consulo.language.Language;
import consulo.language.editor.highlight.EditorHighlighterProvider;
import consulo.language.plain.PlainTextLanguage;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.fileType.FileType;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class TftplEditorHighlighterProvider implements EditorHighlighterProvider {
  @Override
  public EditorHighlighter getEditorHighlighter(@Nullable Project project,
                                                FileType fileType,
                                                @Nullable VirtualFile virtualFile,
                                                EditorColorsScheme colors) {
    Language inferredDataLanguage = guessDataLanguageFileType(project, virtualFile);
    return new TftplEditorHighlighter(project, virtualFile, colors, inferredDataLanguage);
  }

  @Override
  public FileType getFileType() {
    return TftplFileType.INSTANCE;
  }

  private static Language guessDataLanguageFileType(@Nullable Project project, @Nullable VirtualFile virtualFile) {
    if (project == null || virtualFile == null) {
      return PlainTextLanguage.INSTANCE;
    }
    else {
      return TftplFileViewProviderKt.doComputeTemplateDataLanguage(virtualFile, project);
    }
  }
}
