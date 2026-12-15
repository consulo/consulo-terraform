// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.navigation.NavigationRunner;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.psi.PsiElement;
import consulo.language.psi.SmartPointerManager;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.localize.LocalizeValue;
import consulo.navigation.Navigatable;
import consulo.navigation.OpenFileDescriptorFactory;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.virtualFileSystem.VirtualFile;
import java.util.Objects;

public class NavigateToDuplicatesQuickFix implements LocalQuickFix {
  private final SmartPsiElementPointer<PsiElement> psiPointer;

  public NavigateToDuplicatesQuickFix(PsiElement psiElement) {
    psiPointer = SmartPointerManager.createPointer(psiElement);
  }

  @Override
  public boolean startInWriteAction() {
    return false;
  }

  @Override
  public LocalizeValue getName() {
    return HCLLocalize.navigateToDuplicateQuickFixName();
  }

  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    PsiElement element = psiPointer.getElement();
    if (element == null) return;
    if (element instanceof Navigatable navigatable && navigatable.calcNavigateOptions().canNavigate()) {
      NavigationRunner.navigate(project, navigatable, true);
    }
    else {
      VirtualFile file = Objects.requireNonNull(element.getContainingFile()).getOriginalFile().getVirtualFile();
      if (file == null) return;
      NavigationRunner.navigate(project, OpenFileDescriptorFactory.getInstance(project).newBuilder(file).offset(element.getTextOffset()).build(), true);
    }
  }
}
