// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.util;

import consulo.application.progress.ProgressIndicator;
import consulo.application.progress.ProgressManager;
import consulo.execution.process.ExecutionModes;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.install.TfToolType;
import org.intellij.terraform.opentofu.OpenTofuFileType;

import java.util.Arrays;
import java.util.List;

public final class TfExecutorUtilKt {
  private TfExecutorUtilKt() {
  }

  /**
   * Runs the executor synchronously in the current (background) thread, cancellable via the current progress indicator
   * or the interruption of the calling thread.
   */
  public static boolean executeSuspendable(TfExecutor executor) {
    Thread callerThread = Thread.currentThread();
    ProgressIndicator indicator = ProgressManager.getInstance().getProgressIndicator();
    ExecutionModes.SameThreadMode mode = new ExecutionModes.SameThreadMode();
    mode.setShouldCancelFun(o -> callerThread.isInterrupted() || (indicator != null && indicator.isCanceled()));
    boolean result = executor.execute(mode);
    ProgressManager.checkCanceled();
    return result;
  }

  public static TfToolType getApplicableToolType(VirtualFile file) {
    VirtualFile moduleFolder = !file.isDirectory() ? file.getParent() : file;
    VirtualFile[] children = moduleFolder != null ? moduleFolder.getChildren() : null;
    List<VirtualFile> moduleFiles = children != null && children.length > 0 ? Arrays.asList(children) : List.of(file);
    return moduleFiles.stream().anyMatch(it -> !it.isDirectory() && it.getFileType() == OpenTofuFileType.INSTANCE)
           ? TfToolType.OPENTOFU
           : TfToolType.TERRAFORM;
  }
}
