// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.test;

import consulo.language.psi.PsiFile;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

public final class TfTestFileTypeKt {
  private TfTestFileTypeKt() {
  }

  public static boolean isTfTestPsiFile(@Nullable PsiFile file) {
    return file != null && file.getFileType() == TfTestFileType.INSTANCE;
  }

  public static boolean isTfMockPsiFile(@Nullable PsiFile file) {
    if (file == null || !isTfTestPsiFile(file)) return false;
    VirtualFile virtualFile = file.getVirtualFile();
    return virtualFile != null && virtualFile.getName().endsWith(TfTestConstantsKt.TF_MOCK_EXTENSION);
  }
}
