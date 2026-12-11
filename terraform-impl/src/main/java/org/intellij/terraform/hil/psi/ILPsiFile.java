// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.language.file.FileViewProvider;
import consulo.language.impl.psi.PsiFileBase;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.fileType.FileType;
import org.intellij.terraform.hil.HILFileType;
import org.intellij.terraform.hil.HILLanguage;

public class ILPsiFile extends PsiFileBase {
  public ILPsiFile(FileViewProvider viewProvider) {
    super(viewProvider, HILLanguage.INSTANCE);
  }

  @Override
  public FileType getFileType() {
    return HILFileType.INSTANCE;
  }

  @Override
  public String toString() {
    VirtualFile virtualFile = getVirtualFile();
    return "HILFile: " + (virtualFile != null ? virtualFile.getName() : "<unknown>");
  }
}
