// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.file.FileViewProvider;
import consulo.language.file.LanguageFileViewProviderFactory;
import consulo.language.psi.PsiManager;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.hil.psi.template.TftplLanguage;

@ExtensionImpl
public class TftplFileViewProviderFactory implements LanguageFileViewProviderFactory {
  @Override
  public FileViewProvider createFileViewProvider(VirtualFile file, Language language, PsiManager manager, boolean eventSystemEnabled) {
    return new TftplFileViewProvider(manager, file, eventSystemEnabled);
  }

  @Override
  public Language getLanguage() {
    return TftplLanguage.INSTANCE;
  }
}
