// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform;

import consulo.application.Application;
import consulo.application.progress.EmptyProgressIndicator;
import consulo.application.progress.ProgressManager;

import java.util.function.Supplier;

public final class TemporaryProgressIndicatorReincarnationUtilsKt {
  private TemporaryProgressIndicatorReincarnationUtilsKt() {
  }

  //todo the file has to be removed as soon as problems with missing progress indicators in GTD/quick docs/name your place are fixed
  public static <T> T withGuaranteedProgressIndicator(Supplier<T> action) {
    if (Application.get().isDispatchThread() || ProgressManager.getInstance().hasProgressIndicator()) {
      return action.get();
    }
    else {
      return ProgressManager.getInstance().runProcess(action, new EmptyProgressIndicator());
    }
  }
}
