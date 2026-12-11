// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import com.intellij.terraform.template.TftplFileType;
import com.intellij.terraform.template.TftplFileViewProviderKt;
import consulo.language.file.FileTypeManager;
import consulo.virtualFileSystem.VirtualFile;

public final class TfRemoveFileTypeAssociationIntentionKt {
  private TfRemoveFileTypeAssociationIntentionKt() {
  }

  public static boolean isFileWithAlreadyOverriddenTemplateType(VirtualFile file) {
    String extension = file.getExtension();
    return FileTypeManager.getInstance().getFileTypeByFile(file) == TftplFileType.INSTANCE
           && (extension == null || !TftplFileViewProviderKt.knownTemplateExtensions.contains(extension));
  }
}
