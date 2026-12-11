// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.psi;

import com.intellij.terraform.template.TftplFileType;
import consulo.language.file.FileViewProvider;
import consulo.language.impl.psi.PsiFileBase;
import consulo.virtualFileSystem.fileType.FileType;
import org.intellij.terraform.hil.psi.template.TftplLanguage;

public class TftplFile extends PsiFileBase {
  public TftplFile(FileViewProvider viewProvider) {
    super(viewProvider, TftplLanguage.INSTANCE);
  }

  @Override
  public FileType getFileType() {
    return TftplFileType.INSTANCE;
  }

  @Override
  public String toString() {
    return "TftplFile";
  }
}
