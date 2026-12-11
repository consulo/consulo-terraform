// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.local;

import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.config.model.TfAdvancedSettings;
import org.jspecify.annotations.Nullable;

public final class TfLocalSchemaServiceKt {
  private TfLocalSchemaServiceKt() {
  }

  public static final String TERRAFORM_LOCK_FILE_NAME = ".terraform.lock.hcl";

  static final long DAEMON_RESTART_DEBOUNCE_TIMEOUT = 300;

  static final long ORPHAN_COLLECTOR_DEBOUNCE_TIMEOUT = 3000;

  public static boolean getBuildLocalMetadataAutomatically() {
    return TfAdvancedSettings.getInstance().isBuildMetadataAuto();
  }

  public static boolean getBuildLocalMetadataEagerly() {
    return TfAdvancedSettings.getInstance().isBuildMetadataEagerly();
  }

  public static boolean isTfLock(@Nullable VirtualFile virtualFile) {
    return virtualFile != null && virtualFile.getName().equals(TERRAFORM_LOCK_FILE_NAME);
  }
}
