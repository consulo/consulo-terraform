// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.terragrunt.runtime;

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
@State(name = "TerragruntProjectSettings", storages = @Storage("terragrunt.xml"))
public class TerragruntProjectSettings implements PersistentStateComponent<TerragruntProjectSettings>, TfToolSettings {

  private volatile String toolPath = "";

  @Override
  public String getToolPath() {
    return toolPath;
  }

  @Override
  public void setToolPath(String value) {
    toolPath = value.trim();
  }

  @Override
  public TerragruntProjectSettings getState() {
    return this;
  }

  @Override
  public void loadState(TerragruntProjectSettings state) {
    XmlSerializerUtil.copyBean(state, this);
  }

  public static TerragruntProjectSettings getInstance(Project project) {
    return project.getInstance(TerragruntProjectSettings.class);
  }
}
