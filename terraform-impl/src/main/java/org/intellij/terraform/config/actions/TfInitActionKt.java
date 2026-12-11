// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.application.Application;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.config.model.local.TfDirectoryExcludeServiceKt;
import org.intellij.terraform.config.model.local.TfLocalSchemaService;
import org.jspecify.annotations.Nullable;
import java.util.Objects;

public final class TfInitActionKt {
  private TfInitActionKt() {
  }

  public static @Nullable LocalQuickFix createQuickFixNotInitialized(PsiElement element) {
    VirtualFile virtualFile = Objects.requireNonNull(element.getContainingFile()).getVirtualFile();
    if (virtualFile == null) return null;
    if (!isInitRequired(element.getProject(), virtualFile)) return null;

    return new LocalQuickFix() {

      @Override
      public boolean startInWriteAction() {
        return false;
      }

      @Override
      public LocalizeValue getName() {
        return HCLLocalize.actionTfinitrequiredactionText();
      }

      @Override
      public void applyFix(Project project, ProblemDescriptor descriptor) {
        project.getInstance(TfActionService.class)
          .scheduleTerraformInit(Objects.requireNonNull(Objects.requireNonNull(Objects.requireNonNull(descriptor.getPsiElement()).getContainingFile()).getVirtualFile()), false);
      }

    };
  }

  public static boolean isInitRequired(Project project, VirtualFile virtualFile) {
    VirtualFile lock = project.getInstance(TfLocalSchemaService.class).findLockFile(virtualFile);
    if (lock == null) return true;
    VirtualFile terraformDirectory = Objects.requireNonNull(lock.getParent()).findChild(TfDirectoryExcludeServiceKt.TF_DIRECTORY_NAME);
    if (terraformDirectory == null) return true;
    return !terraformDirectory.isDirectory() || Objects.requireNonNull(terraformDirectory.getChildren()).length == 0;
  }

  public static boolean isInitializedDir(PsiFile file) {
    return Application.get().isUnitTestMode() || !isInitRequired(file.getProject(), Objects.requireNonNull(file.getVirtualFile()));
  }
}
