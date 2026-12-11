// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.terragrunt;

import consulo.language.psi.PsiFile;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

public final class UtilKt {
  private UtilKt() {
  }

  public static boolean isTerragruntPsiFile(@Nullable PsiFile file) {
    return file != null && file.getFileType() == TerragruntFileType.INSTANCE;
  }

  public static boolean isTerragruntStack(@Nullable PsiFile file) {
    if (file == null || !isTerragruntPsiFile(file)) return false;
    VirtualFile virtualFile = file.getVirtualFile();
    return virtualFile != null && virtualFile.getName().endsWith(TerragruntFileTypeKt.TERRAGRUNT_STACK_FILE);
  }
}
