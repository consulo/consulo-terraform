// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu.runtime;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.project.Project;
import consulo.util.xml.serializer.XmlSerializerUtil;
import jakarta.inject.Singleton;
import org.intellij.terraform.runtime.TfToolSettings;

@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
@State(name = "OpenTofuProjectSettings", storages = @Storage("opentofu_settings.xml"))
public class OpenTofuProjectSettings implements PersistentStateComponent<OpenTofuProjectSettings>, TfToolSettings {

  private volatile String toolPath = "";

  private boolean isFormattedBeforeCommit = false;

  @Override
  public String getToolPath() {
    return toolPath;
  }

  @Override
  public void setToolPath(String value) {
    toolPath = value.trim();
  }

  public boolean isFormattedBeforeCommit() {
    return isFormattedBeforeCommit;
  }

  public void setFormattedBeforeCommit(boolean formattedBeforeCommit) {
    isFormattedBeforeCommit = formattedBeforeCommit;
  }

  @Override
  public OpenTofuProjectSettings getState() {
    return this;
  }

  @Override
  public void loadState(OpenTofuProjectSettings state) {
    XmlSerializerUtil.copyBean(state, this);
  }

  public static OpenTofuProjectSettings getInstance(Project project) {
    return project.getInstance(OpenTofuProjectSettings.class);
  }
}
