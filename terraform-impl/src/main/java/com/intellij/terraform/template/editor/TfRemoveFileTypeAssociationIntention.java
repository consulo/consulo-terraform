// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import com.intellij.terraform.template.TftplFileTypeOverrides;
import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.language.editor.intention.IntentionAction;
import consulo.language.editor.intention.IntentionMetaData;
import consulo.language.psi.PsiFile;
import consulo.language.template.TemplateDataLanguageMappings;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.TftplLocalize;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;
import java.util.Objects;

@ExtensionImpl
@IntentionMetaData(
  ignoreId = "TfRemoveFileTypeAssociationIntention",
  categories = {"Terraform", "Terraform Template"},
  fileExtensions = "tftpl"
)
public class TfRemoveFileTypeAssociationIntention implements IntentionAction {

  @Override
  public boolean startInWriteAction() {
    return false;
  }

  @Override
  public LocalizeValue getText() {
    return TftplLocalize.inspectionPossibleTemplateRemoveAssociationFixName();
  }

  @Override
  public boolean isAvailable(Project project, @Nullable Editor editor, @Nullable PsiFile psiFile) {
    if (psiFile == null) return false;
    VirtualFile virtualFile = psiFile.getVirtualFile();
    return virtualFile != null && TfRemoveFileTypeAssociationIntentionKt.isFileWithAlreadyOverriddenTemplateType(virtualFile);
  }

  @Override
  public void invoke(Project project, @Nullable Editor editor, @Nullable PsiFile psiFile) {
    if (psiFile == null) return;
    TftplFileTypeOverrides.getInstance().removeFile(Objects.requireNonNull(psiFile.getVirtualFile()));
    TemplateDataLanguageMappings.getInstance(project).setMapping(psiFile.getVirtualFile(), null);
  }
}
