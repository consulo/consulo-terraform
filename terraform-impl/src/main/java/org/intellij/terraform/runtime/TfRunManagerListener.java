// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.TopicImpl;
import consulo.execution.RunnerAndConfigurationSettings;
import consulo.execution.event.RunManagerListener;
import consulo.execution.event.RunManagerListenerEvent;
import consulo.fileEditor.FileEditor;
import consulo.fileEditor.FileEditorManager;
import consulo.language.editor.DaemonCodeAnalyzer;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import jakarta.inject.Inject;
import org.intellij.terraform.UtilKt;

@TopicImpl(ComponentScope.PROJECT)
public class TfRunManagerListener implements RunManagerListener {
  private final Project project;

  @Inject
  public TfRunManagerListener(Project project) {
    this.project = project;
  }

  @Override
  public void runConfigurationAdded(RunManagerListenerEvent event) {
    updateIfTfCompatible(event.getSettings());
  }

  @Override
  public void runConfigurationRemoved(RunManagerListenerEvent event) {
    updateIfTfCompatible(event.getSettings());
  }

  @Override
  public void runConfigurationChanged(RunManagerListenerEvent event) {
    updateIfTfCompatible(event.getSettings());
  }

  private void updateIfTfCompatible(RunnerAndConfigurationSettings settings) {
    if (settings.getType() instanceof TfToolConfigurationTypeBase) {
      refreshFileGutters();
    }
  }

  private void refreshFileGutters() {
    PsiManager psiManager = PsiManager.getInstance(project);
    DaemonCodeAnalyzer daemonAnalyzer = DaemonCodeAnalyzer.getInstance(project);

    for (FileEditor editor : FileEditorManager.getInstance(project).getAllEditors()) {
      VirtualFile file = editor.getFile();
      if (file == null || !UtilKt.isTfOrTofuExtension(file.getExtension())) continue;
      PsiFile psiFile = psiManager.findFile(file);
      if (psiFile != null) {
        daemonAnalyzer.restart(psiFile);
      }
    }
  }
}
