// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.project.Project;
import org.intellij.terraform.install.TfToolType;
import org.jspecify.annotations.Nullable;

/**
 * Both methods block: call them from a background thread or under a progress.
 */
@ServiceAPI(ComponentScope.PROJECT)
public interface TfToolPathDetector {

  static TfToolPathDetector getInstance(Project project) {
    return project.getInstance(TfToolPathDetector.class);
  }

  default boolean detectAndVerifyTool(TfToolType toolType, boolean overrideExistingValue) {
    return true;
  }

  @Nullable String detect(String path);
}
