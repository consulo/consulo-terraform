// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.copyright;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.copyright.UpdateCopyrightsProvider;
import consulo.language.copyright.UpdatePsiFileCopyright;
import consulo.language.copyright.config.CopyrightFileConfig;
import consulo.language.copyright.config.CopyrightProfile;
import consulo.language.copyright.ui.TemplateCommentPanel;
import consulo.language.psi.PsiComment;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiWhiteSpace;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.project.Project;
import consulo.virtualFileSystem.fileType.FileType;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.TerraformFileType;

/**
 * Copyright updater of Terraform files, {@link OpenTofuUpdateCopyrightsProvider} handles OpenTofu files the same way.
 */
@ExtensionImpl
public class TfUpdateCopyrightsProvider extends UpdateCopyrightsProvider<CopyrightFileConfig> {
  @Override
  public FileType getFileType() {
    return TerraformFileType.INSTANCE;
  }

  @Override
  public UpdatePsiFileCopyright<CopyrightFileConfig> createInstance(PsiFile file, CopyrightProfile copyrightProfile) {
    return new UpdatePsiFileCopyright<>(file, copyrightProfile) {
      @Override
      protected boolean accept() {
        return UtilKt.isTfOrTofuPsiFile(getFile());
      }

      @Override
      @RequiredReadAction
      @SuppressWarnings("NullAway") // an empty file has no children: checkComments() accepts null bounds
      protected void scanFile() {
        PsiElement firstChild = getFile().getFirstChild();
        checkComments(firstChild, PsiTreeUtil.skipSiblingsForward(firstChild, PsiComment.class, PsiWhiteSpace.class), true);
      }
    };
  }

  @Override
  public CopyrightFileConfig createDefaultOptions() {
    CopyrightFileConfig options = new CopyrightFileConfig();
    options.setFileTypeOverride(CopyrightFileConfig.USE_TEXT);
    options.setBlock(false);
    options.setPrefixLines(false);
    return options;
  }

  @Override
  public TemplateCommentPanel createConfigurable(Project project, TemplateCommentPanel parentPane, FileType fileType) {
    return new TemplateCommentPanel(fileType, parentPane, project);
  }
}
