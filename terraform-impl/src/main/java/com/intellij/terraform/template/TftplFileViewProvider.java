// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template;

import consulo.application.Application;
import consulo.language.Language;
import consulo.language.ast.IElementType;
import consulo.language.impl.file.MultiplePsiFilesPerDocumentFileViewProvider;
import consulo.language.impl.psi.PsiFileImpl;
import consulo.language.parser.ParserDefinition;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.template.ConfigurableTemplateLanguageFileViewProvider;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.hil.psi.template.TftplLanguage;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

public class TftplFileViewProvider extends MultiplePsiFilesPerDocumentFileViewProvider implements ConfigurableTemplateLanguageFileViewProvider {
  private final Language givenDataLanguage;

  public TftplFileViewProvider(PsiManager psiManager, VirtualFile virtualFile, boolean eventSystemEnabled) {
    this(psiManager, virtualFile, eventSystemEnabled,
         TftplFileViewProviderKt.doComputeTemplateDataLanguage(virtualFile, psiManager.getProject()));
  }

  public TftplFileViewProvider(PsiManager psiManager,
                               VirtualFile virtualFile,
                               boolean eventSystemEnabled,
                               Language givenDataLanguage) {
    super(psiManager, virtualFile, eventSystemEnabled);
    this.givenDataLanguage = givenDataLanguage;
  }

  @Override
  protected @Nullable PsiFile createFile(Language lang) {
    ParserDefinition dataLanguageParser = ParserDefinition.forLanguage(Application.get(), lang);
    if (dataLanguageParser == null) return null;

    if (lang == getBaseLanguage()) {
      return dataLanguageParser.createFile(this);
    }
    else if (lang == getTemplateDataLanguage()) {
      PsiFileImpl file = (PsiFileImpl)dataLanguageParser.createFile(this);
      file.setContentElementType(TftplFileViewProviderKt.TEMPLATE_DATA);
      return file;
    }
    else {
      return null;
    }
  }

  @Override
  public @Nullable IElementType getContentElementType(Language language) {
    return language == getTemplateDataLanguage() ? TftplFileViewProviderKt.TEMPLATE_DATA : null;
  }

  @Override
  public Language getBaseLanguage() {
    return TftplLanguage.INSTANCE;
  }

  @Override
  public Set<Language> getLanguages() {
    Set<Language> languages = new HashSet<>();
    languages.add(getBaseLanguage());
    languages.add(getTemplateDataLanguage());
    return languages;
  }

  @Override
  protected MultiplePsiFilesPerDocumentFileViewProvider cloneInner(VirtualFile fileCopy) {
    return new TftplFileViewProvider(getManager(), fileCopy, false,
                                     TftplFileViewProviderKt.doComputeTemplateDataLanguage(getVirtualFile(), getManager().getProject()));
  }

  @Override
  public Language getTemplateDataLanguage() {
    return givenDataLanguage;
  }
}
