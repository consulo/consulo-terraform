// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.local;

import consulo.virtualFileSystem.VirtualFile;

public final class TfDirectoryExcludeServiceKt {
  private TfDirectoryExcludeServiceKt() {
  }

  public static boolean isValidTfDirectory(VirtualFile file) {
    return file.isValid() && file.isDirectory() && file.getName().equals(TF_DIRECTORY_NAME);
  }

  public static final String TF_DIRECTORY_NAME = ".terraform";
}
