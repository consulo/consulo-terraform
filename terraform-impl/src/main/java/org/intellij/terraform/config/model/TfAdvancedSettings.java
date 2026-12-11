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
package org.intellij.terraform.config.model;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.application.Application;
import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.util.xml.serializer.XmlSerializerUtil;
import jakarta.inject.Singleton;

/**
 * Application-level Terraform "advanced settings" (ids {@code org.intellij.terraform.*}).
 * Values and defaults correspond to the {@code advancedSetting} declarations of the plugin.
 */
@State(name = "TerraformAdvancedSettings", storages = @Storage("terraform.xml"))
@ServiceAPI(ComponentScope.APPLICATION)
@ServiceImpl
@Singleton
public class TfAdvancedSettings implements PersistentStateComponent<TfAdvancedSettings.State> {
  public static class State {
    // org.intellij.terraform.config.documentation.download
    public boolean documentationDownload = true;
    // org.intellij.terraform.config.build.metadata.auto
    public boolean buildMetadataAuto = true;
    // org.intellij.terraform.config.build.metadata.eagerly
    public boolean buildMetadataEagerly = false;
    // org.intellij.terraform.use.global.meta
    public boolean useGlobalMeta = false;
    // org.intellij.terraform.config.variables.deep.search
    public boolean variablesDeepSearch = true;
    // org.intellij.terraform.code.vision.usages.limit
    public int codeVisionUsagesLimit = 50;
  }

  private State myState = new State();

  public static TfAdvancedSettings getInstance() {
    return Application.get().getInstance(TfAdvancedSettings.class);
  }

  @Override
  public State getState() {
    return myState;
  }

  @Override
  public void loadState(State state) {
    XmlSerializerUtil.copyBean(state, myState);
  }

  public boolean isDocumentationDownload() {
    return myState.documentationDownload;
  }

  public void setDocumentationDownload(boolean value) {
    myState.documentationDownload = value;
  }

  public boolean isBuildMetadataAuto() {
    return myState.buildMetadataAuto;
  }

  public void setBuildMetadataAuto(boolean value) {
    myState.buildMetadataAuto = value;
  }

  public boolean isBuildMetadataEagerly() {
    return myState.buildMetadataEagerly;
  }

  public void setBuildMetadataEagerly(boolean value) {
    myState.buildMetadataEagerly = value;
  }

  public boolean isUseGlobalMeta() {
    return myState.useGlobalMeta;
  }

  public void setUseGlobalMeta(boolean value) {
    myState.useGlobalMeta = value;
  }

  public boolean isVariablesDeepSearch() {
    return myState.variablesDeepSearch;
  }

  public void setVariablesDeepSearch(boolean value) {
    myState.variablesDeepSearch = value;
  }

  public int getCodeVisionUsagesLimit() {
    return myState.codeVisionUsagesLimit;
  }

  public void setCodeVisionUsagesLimit(int value) {
    myState.codeVisionUsagesLimit = value;
  }
}
