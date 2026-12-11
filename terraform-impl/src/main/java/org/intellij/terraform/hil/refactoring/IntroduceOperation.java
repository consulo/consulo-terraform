// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.refactoring;

import consulo.codeEditor.Editor;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import org.intellij.terraform.config.refactoring.BaseIntroduceOperation;
import org.intellij.terraform.hil.psi.ILExpression;
import org.jspecify.annotations.Nullable;

public class IntroduceOperation extends BaseIntroduceOperation<ILExpression> {
  public IntroduceOperation(Project project, Editor editor, PsiFile file, @Nullable String name) {
    super(project, editor, file, name);
  }
}
