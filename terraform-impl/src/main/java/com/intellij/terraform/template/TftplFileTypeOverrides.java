/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.terraform.template;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.application.Application;
import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.document.util.FileContentUtilCore;
import consulo.util.xml.serializer.XmlSerializerUtil;
import consulo.virtualFileSystem.VirtualFile;
import jakarta.inject.Singleton;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Stores files explicitly associated with {@link TftplFileType} by the user ("Treat file as a Terraform template" quick fix),
 * independently of their extension. {@link TftplFileType} reports such files as its own via
 * {@link consulo.virtualFileSystem.fileType.FileTypeIdentifiableByVirtualFile#isMyFileType(VirtualFile)}.
 */
@Singleton
@ServiceAPI(ComponentScope.APPLICATION)
@ServiceImpl
@State(name = "TftplFileTypeOverrides", storages = @Storage("tftplFileTypeOverrides.xml"))
public final class TftplFileTypeOverrides implements PersistentStateComponent<TftplFileTypeOverrides.OverridesState> {
  public static class OverridesState {
    public Set<String> fileUrls = new LinkedHashSet<>();
  }

  private volatile OverridesState myState = new OverridesState();

  public static TftplFileTypeOverrides getInstance() {
    return Application.get().getInstance(TftplFileTypeOverrides.class);
  }

  public boolean isOverridden(VirtualFile file) {
    Set<String> urls = myState.fileUrls;
    return !urls.isEmpty() && urls.contains(file.getUrl());
  }

  public void addFile(VirtualFile file) {
    if (file.isDirectory()) return;
    OverridesState newState = copyState();
    if (newState.fileUrls.add(file.getUrl())) {
      myState = newState;
      onFileSettingsChanged(file);
    }
  }

  public void removeFile(VirtualFile file) {
    OverridesState newState = copyState();
    if (newState.fileUrls.remove(file.getUrl())) {
      myState = newState;
      onFileSettingsChanged(file);
    }
  }

  private OverridesState copyState() {
    OverridesState newState = new OverridesState();
    newState.fileUrls = new LinkedHashSet<>(myState.fileUrls);
    return newState;
  }

  private static void onFileSettingsChanged(VirtualFile file) {
    // later because the change may be requested from a write-unsafe context
    Application.get().invokeLater(() -> FileContentUtilCore.reparseFiles(Collections.singletonList(file)));
  }

  @Override
  public OverridesState getState() {
    return myState;
  }

  @Override
  public void loadState(OverridesState state) {
    OverridesState newState = new OverridesState();
    XmlSerializerUtil.copyBean(state, newState);
    newState.fileUrls = new LinkedHashSet<>(newState.fileUrls);
    myState = newState;
  }
}
