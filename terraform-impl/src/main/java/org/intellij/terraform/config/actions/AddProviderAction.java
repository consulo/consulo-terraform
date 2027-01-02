// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.codeEditor.Editor;
import consulo.language.editor.inspection.EditorQuickFixOnPsiElement;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.intention.preview.IntentionPreviewInfo;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.SmartPointerManager;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.jspecify.annotations.Nullable;

public class AddProviderAction extends EditorQuickFixOnPsiElement {

  public AddProviderAction(PsiElement element) {
    super(element);
  }

  @Override
  public LocalizeValue getText() {
    return HCLLocalize.actionAddprovideractionText();
  }

  @Override
  public void invoke(Project project, PsiFile psiFile, @Nullable Editor editor, PsiElement startElement, PsiElement endElement) {
    if (editor != null && startElement instanceof HCLBlock block) {
      ImportProviderService.getInstance(project).scheduleAddProvider(editor, SmartPointerManager.createPointer(block));
    }
  }

  @Override
  public IntentionPreviewInfo generatePreview(Project project, ProblemDescriptor previewDescriptor) {
    return IntentionPreviewInfo.EMPTY;
  }

  @Override
  public boolean isAvailable(Project project, PsiFile psiFile, PsiElement startElement, PsiElement endElement) {
    // the editor is not passed to this method by the platform, invoke() checks it
    return UtilKt.isTfOrTofuPsiFile(psiFile)
           && startElement instanceof HCLBlock block
           && block.getNameElements().length >= 2;
  }
}
