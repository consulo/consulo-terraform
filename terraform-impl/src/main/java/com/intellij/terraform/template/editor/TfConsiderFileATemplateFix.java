// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import com.intellij.terraform.template.TftplFileTypeOverrides;
import com.intellij.terraform.template.TftplFileViewProviderKt;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.template.TemplateDataLanguageMappings;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.TftplLocalize;
import consulo.virtualFileSystem.VirtualFile;

public class TfConsiderFileATemplateFix implements LocalQuickFix {
  private final VirtualFile file;

  public TfConsiderFileATemplateFix(VirtualFile file) {
    this.file = file;
  }

  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    String dataLanguageExtension = file.getExtension();
    if (dataLanguageExtension != null && !dataLanguageExtension.isBlank()) {
      Language possibleDataLanguage = TftplFileViewProviderKt.getLanguageByExtension(dataLanguageExtension);
      TemplateDataLanguageMappings.getInstance(project).setMapping(file, possibleDataLanguage);
    }
    TftplFileTypeOverrides.getInstance().addFile(file);
  }

  @Override
  public LocalizeValue getName() {
    return TftplLocalize.inspectionPossibleTemplateAddAssociationFixName();
  }
}
