// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template;

import consulo.language.Language;
import consulo.language.ast.IElementType;
import consulo.language.file.FileTypeManager;
import consulo.language.file.LanguageFileType;
import consulo.language.impl.psi.template.OuterLanguageElementType;
import consulo.language.impl.psi.template.TemplateDataElementType;
import consulo.language.plain.PlainTextLanguage;
import consulo.language.psi.LanguageSubstitutors;
import consulo.language.template.TemplateDataLanguageMappings;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.fileType.FileType;
import org.intellij.terraform.hil.psi.template.TftplLanguage;
import org.intellij.terraform.hil.psi.template.TftplTokenTypes;
import org.jspecify.annotations.Nullable;

import java.util.Set;

public final class TftplFileViewProviderKt {
  public static final Set<String> knownTemplateExtensions = Set.of("tftpl", "tfpl");

  private static final IElementType TEMPLATE_FRAGMENT = new OuterLanguageElementType("TerraformTemplateSegmentElementType", TftplLanguage.INSTANCE);
  static final IElementType TEMPLATE_DATA = new TemplateDataElementType("TerraformTemplateTextElementType",
                                                                        TftplLanguage.INSTANCE,
                                                                        TftplTokenTypes.DATA_LANGUAGE_TOKEN_UNPARSED,
                                                                        TEMPLATE_FRAGMENT);

  private TftplFileViewProviderKt() {
  }

  // Note that the language MUST be computed for a physical virtual file, not a copy -
  // otherwise a mapping from the TemplateDataLanguageMappings would not be used resulting in inability to parse a file!
  public static Language doComputeTemplateDataLanguage(VirtualFile virtualFile, Project project) {
    Language dataLanguage = TemplateDataLanguageMappings.getInstance(project).getMapping(virtualFile);
    if (dataLanguage == null) {
      dataLanguage = tryGuessLanguageByCompositeExtension(virtualFile.getName());
    }
    if (dataLanguage == null) {
      dataLanguage = PlainTextLanguage.INSTANCE;
    }
    Language substituteLang = LanguageSubstitutors.substituteLanguage(dataLanguage, virtualFile, project);
    if (TemplateDataLanguageMappings.getTemplateableLanguages().contains(substituteLang)) {
      return substituteLang;
    }
    else {
      return dataLanguage;
    }
  }

  private static @Nullable Language tryGuessLanguageByCompositeExtension(String fileName) {
    String[] parts = fileName.split("\\.", -1);
    if (parts.length != 3) return null;
    String maybeDataLanguageExtension = parts[1];
    String maybeTemplateLanguageExtension = parts[2];

    if (!knownTemplateExtensions.contains(maybeTemplateLanguageExtension)) return null;
    return getLanguageByExtension(maybeDataLanguageExtension);
  }

  public static @Nullable Language getLanguageByExtension(String maybeDataLanguageExtension) {
    FileType fileType = FileTypeManager.getInstance().getFileTypeByExtension(maybeDataLanguageExtension);
    return fileType instanceof LanguageFileType languageFileType ? languageFileType.getLanguage() : null;
  }
}
