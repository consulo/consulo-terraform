// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.annotation.component.ActionImpl;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.image.Image;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

@ActionImpl(id = "TfInitAction")
public class TfInitAction extends TfExternalToolsAction {
  private final boolean notifyOnSuccess;

  public TfInitAction() {
    this(HCLLocalize.actionTfinitactionText(), HCLLocalize.actionTfinitactionDescription(), null, true);
  }

  protected TfInitAction(LocalizeValue text, LocalizeValue description, @Nullable Image icon, boolean notifyOnSuccess) {
    super(text, description, icon);
    this.notifyOnSuccess = notifyOnSuccess;
  }

  @Override
  protected void doInvoke(Project project, String title, VirtualFile... virtualFiles) {
    if (virtualFiles.length > 0) {
      project.getInstance(TfActionService.class).initTerraform(virtualFiles[0], notifyOnSuccess);
    }
  }

}
