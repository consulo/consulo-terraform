// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.language.Language;
import consulo.language.file.FileViewProvider;
import consulo.language.impl.psi.PsiFileBase;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.fileType.FileType;
import org.intellij.terraform.hcl.HILCompatibleLanguage;
import org.intellij.terraform.hcl.psi.HCLFile;

@NullMarked
public class HCLFileImpl extends PsiFileBase implements HCLFile {
  public HCLFileImpl(FileViewProvider fileViewProvider, Language language) {
    super(fileViewProvider, language);
  }

  @Override
  public boolean isInterpolationsAllowed() {
    return getLanguage() instanceof HILCompatibleLanguage;
  }

  @Override
  public FileType getFileType() {
    return getViewProvider().getVirtualFile().getFileType();
  }

  @Override
  public String toString() {
    VirtualFile virtualFile = getVirtualFile();
    return "HCLFile: " + (virtualFile != null ? virtualFile.getName() : "<unknown>");
  }
}
