// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.refactoring;

import consulo.codeEditor.Editor;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

public class BaseIntroduceOperation<T extends PsiElement> {
  private final Project project;
  private final Editor editor;
  private final PsiFile file;
  private @Nullable String name;
  private boolean isReplaceAll = false;
  private @Nullable PsiElement element = null;
  private @Nullable T initializer = null;
  private List<PsiElement> occurrences = Collections.emptyList();
  private @Nullable Collection<String> suggestedNames = null;

  public BaseIntroduceOperation(Project project, Editor editor, PsiFile file, @Nullable String name) {
    this.project = project;
    this.editor = editor;
    this.file = file;
    this.name = name;
  }

  public Project getProject() {
    return project;
  }

  public Editor getEditor() {
    return editor;
  }

  public PsiFile getFile() {
    return file;
  }

  public @Nullable String getName() {
    return name;
  }

  public void setName(@Nullable String name) {
    this.name = name;
  }

  public boolean isReplaceAll() {
    return isReplaceAll;
  }

  public void setReplaceAll(boolean replaceAll) {
    isReplaceAll = replaceAll;
  }

  public @Nullable PsiElement getElement() {
    return element;
  }

  public void setElement(@Nullable PsiElement element) {
    this.element = element;
  }

  public @Nullable T getInitializer() {
    return initializer;
  }

  public void setInitializer(@Nullable T initializer) {
    this.initializer = initializer;
  }

  public List<PsiElement> getOccurrences() {
    return occurrences;
  }

  public void setOccurrences(List<PsiElement> occurrences) {
    this.occurrences = occurrences;
  }

  public @Nullable Collection<String> getSuggestedNames() {
    return suggestedNames;
  }

  public void setSuggestedNames(@Nullable Collection<String> suggestedNames) {
    this.suggestedNames = suggestedNames;
  }
}
