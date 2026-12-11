// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.document.util.TextRange;
import consulo.language.Language;
import consulo.language.impl.psi.FakePsiElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * Based on RenameableFakePsiElement from the platform
 */
public abstract class RenameableFakePsiElement extends FakePsiElement {
  private final PsiElement myParent;

  protected RenameableFakePsiElement(PsiElement myParent) {
    this.myParent = myParent;
  }

  @Override
  public PsiElement getParent() {
    return myParent;
  }

  @Override
  public PsiFile getContainingFile() {
    return Objects.requireNonNull(myParent.getContainingFile());
  }

  @Override
  public abstract @Nullable String getName();

  @Override
  public Language getLanguage() {
    return getContainingFile().getLanguage();
  }

  @Override
  public Project getProject() {
    return myParent.getProject();
  }

  @Override
  public PsiManager getManager() {
    return PsiManager.getInstance(getProject());
  }

  @Override
  public TextRange getTextRange() {
    return TextRange.from(0, 0);
  }
}
