// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.editor;

import consulo.language.CommenterDataHolder;
import consulo.language.psi.PsiFile;
import consulo.util.dataholder.Key;
import org.jspecify.annotations.Nullable;

public class HCLCommenterDataHolder extends CommenterDataHolder {
  private static final Key<PsiFile> PSI_FILE_KEY = Key.create("HCL_COMMENTER_PSI_FILE");

  public HCLCommenterDataHolder(PsiFile file) {
    putUserData(PSI_FILE_KEY, file);
  }

  public @Nullable PsiFile getPsiFile() {
    return getUserData(PSI_FILE_KEY);
  }
}
