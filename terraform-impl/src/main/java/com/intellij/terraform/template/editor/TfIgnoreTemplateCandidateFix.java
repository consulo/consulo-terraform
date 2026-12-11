// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import consulo.language.editor.DaemonCodeAnalyzer;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.psi.PsiFile;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.TftplLocalize;
import org.intellij.terraform.runtime.TfProjectSettings;
import java.util.Objects;

public class TfIgnoreTemplateCandidateFix implements LocalQuickFix {
  private final SmartPsiElementPointer<PsiFile> filePointer;

  public TfIgnoreTemplateCandidateFix(SmartPsiElementPointer<PsiFile> filePointer) {
    this.filePointer = filePointer;
  }

  @Override
  public LocalizeValue getName() {
    return TftplLocalize.inspectionPossibleTemplateIgnoreAssociationFixName();
  }

  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    PsiFile psiFile = filePointer.getElement();
    if (psiFile == null) return;
    TfProjectSettings.getInstance(project).addIgnoredTemplateCandidate(Objects.requireNonNull(psiFile.getVirtualFile()).getUrl());
    DaemonCodeAnalyzer.getInstance(project).restart(psiFile);
  }
}
