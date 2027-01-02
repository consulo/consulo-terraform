// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import com.intellij.terraform.template.TftplFileTypeOverrides;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.intention.IntentionContext;
import consulo.language.editor.intention.SingleFixIntentionTool;
import consulo.language.psi.PsiFile;
import consulo.language.template.TemplateDataLanguageMappings;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.TftplLocalize;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.config.TerraformLanguage;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

@ExtensionImpl
public class TfRemoveFileTypeAssociationIntention extends SingleFixIntentionTool {
  @Override
  public String getId() {
    return "TfRemoveFileTypeAssociationIntention";
  }

  @Override
  public Language getLanguage() {
    return TerraformLanguage.INSTANCE;
  }

  @Override
  public LocalizeValue[] getGroupPath() {
    return new LocalizeValue[]{TftplLocalize.intentionGroupTerraformTemplate()};
  }

  @Override
  public LocalizeValue getDescription() {
    return TftplLocalize.intentionTfRemoveFileTypeAssociationDescription();
  }

  @Override
  public boolean startInWriteAction() {
    return false;
  }

  @Override
  public LocalizeValue getName() {
    return TftplLocalize.inspectionPossibleTemplateRemoveAssociationFixName();
  }

  @Override
  @RequiredReadAction
  protected @Nullable LocalizeValue getFixName(IntentionContext context) {
    PsiFile psiFile = context.file();
    if (psiFile == null) return null;
    VirtualFile virtualFile = psiFile.getVirtualFile();
    return virtualFile != null && TfRemoveFileTypeAssociationIntentionKt.isFileWithAlreadyOverriddenTemplateType(virtualFile)
        ? getName()
        : null;
  }

  @Override
  protected void applyFix(IntentionContext context) {
    Project project = context.project();
    PsiFile psiFile = context.file();
    if (psiFile == null) return;
    TftplFileTypeOverrides.getInstance().removeFile(Objects.requireNonNull(psiFile.getVirtualFile()));
    TemplateDataLanguageMappings.getInstance(project).setMapping(psiFile.getVirtualFile(), null);
  }
}
