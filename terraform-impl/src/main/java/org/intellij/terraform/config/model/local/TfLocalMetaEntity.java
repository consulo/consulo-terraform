// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.local;

import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.VirtualFileManager;
import org.jspecify.annotations.Nullable;

/**
 * Persistent record of a locally built provider model: which lock file (and its timestamp) the model json was generated for.
 * <p>
 * Stored by {@link TfLocalSchemaService} in the project workspace file (XML serialized bean).
 */
public class TfLocalMetaEntity {
  private int timeStampLow;

  private int timeStampHigh;

  private String jsonPath = "";

  // url of the lock file
  private String lockFile = "";

  public TfLocalMetaEntity() {
  }

  public TfLocalMetaEntity(int timeStampLow, int timeStampHigh, String jsonPath, String lockFile) {
    this.timeStampLow = timeStampLow;
    this.timeStampHigh = timeStampHigh;
    this.jsonPath = jsonPath;
    this.lockFile = lockFile;
  }

  public int getTimeStampLow() {
    return timeStampLow;
  }

  public void setTimeStampLow(int timeStampLow) {
    this.timeStampLow = timeStampLow;
  }

  public int getTimeStampHigh() {
    return timeStampHigh;
  }

  public void setTimeStampHigh(int timeStampHigh) {
    this.timeStampHigh = timeStampHigh;
  }

  public String getJsonPath() {
    return jsonPath;
  }

  public void setJsonPath(String jsonPath) {
    this.jsonPath = jsonPath;
  }

  public String getLockFile() {
    return lockFile;
  }

  public void setLockFile(String lockFile) {
    this.lockFile = lockFile;
  }

  public long timeStamp() {
    return ((long)timeStampLow & 0xFFFFFFFFL) | ((long)timeStampHigh << 32);
  }

  public @Nullable VirtualFile lockVirtualFile() {
    return VirtualFileManager.getInstance().findFileByUrl(lockFile);
  }
}
