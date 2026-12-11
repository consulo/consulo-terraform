// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.stack.component;

import consulo.language.psi.PsiFile;
import org.jspecify.annotations.Nullable;

public final class TfComponentCompletionContributorKt {
  private TfComponentCompletionContributorKt() {
  }

  public static boolean isTfComponentPsiFile(@Nullable PsiFile file) {
    return file != null && file.getFileType() == TfComponentFileType.INSTANCE;
  }
}
