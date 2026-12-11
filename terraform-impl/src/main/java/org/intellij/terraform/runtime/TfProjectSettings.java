// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.project.Project;
import consulo.util.xml.serializer.XmlSerializerUtil;
import consulo.util.xml.serializer.annotation.Property;
import jakarta.inject.Singleton;

import java.util.HashSet;
import java.util.Set;

@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
@State(name = "TerraformProjectSettings", storages = @Storage("terraform.xml"))
public class TfProjectSettings implements PersistentStateComponent<TfProjectSettings>, TfToolSettings {
  @Property
  private Set<String> ignoredTemplateCandidatePaths = new HashSet<>();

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

  public void addIgnoredTemplateCandidate(String filePath) {
    ignoredTemplateCandidatePaths.add(filePath);
  }

  public boolean isIgnoredTemplateCandidate(String filePath) {
    return ignoredTemplateCandidatePaths.contains(filePath);
  }

  @Override
  public TfProjectSettings getState() {
    return this;
  }

  @Override
  public void loadState(TfProjectSettings state) {
    XmlSerializerUtil.copyBean(state, this);
  }

  public static TfProjectSettings getInstance(Project project) {
    return project.getInstance(TfProjectSettings.class);
  }
}
