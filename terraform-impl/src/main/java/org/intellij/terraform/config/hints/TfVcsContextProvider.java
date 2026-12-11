// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.hints;

import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.language.Language;
import consulo.language.psi.PsiElement;
import consulo.ui.event.ComponentEvent;
import consulo.versionControlSystem.codeVision.VcsCodeVisionLanguageContext;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLFile;

@ExtensionImpl
public class TfVcsContextProvider implements VcsCodeVisionLanguageContext {
  @Override
  public boolean isAccepted(PsiElement element) {
    return element instanceof HCLBlock && element.getParent() instanceof HCLFile;
  }

  @Override
  public void handleClick(ComponentEvent<?> event, Editor editor, PsiElement element) {
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
