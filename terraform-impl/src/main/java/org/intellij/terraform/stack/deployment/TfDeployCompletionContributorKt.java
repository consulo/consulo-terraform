// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.stack.deployment;

import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiFilePattern;
import consulo.language.pattern.StandardPatterns;
import consulo.language.psi.PsiFile;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.jspecify.annotations.Nullable;

public final class TfDeployCompletionContributorKt {
  private TfDeployCompletionContributorKt() {
  }

  public static final PsiFilePattern.Capture<HCLFile> TfDeployFile = PlatformPatterns.psiFile(HCLFile.class)
    .withFileType(StandardPatterns.instanceOf(TfDeployFileType.class));

  public static boolean isTfDeployPsiFile(@Nullable PsiFile file) {
    return file != null && file.getFileType() == TfDeployFileType.INSTANCE;
  }
}
