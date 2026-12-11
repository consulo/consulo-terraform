// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.refactoring;

import consulo.codeEditor.Editor;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.jspecify.annotations.Nullable;

/**
 * occurrences could be HCLElement or ILElement or part of some string
 */
public class IntroduceOperation extends BaseIntroduceOperation<HCLElement> {
  public IntroduceOperation(Project project, Editor editor, PsiFile file, @Nullable String name) {
    super(project, editor, file, name);
  }
}
