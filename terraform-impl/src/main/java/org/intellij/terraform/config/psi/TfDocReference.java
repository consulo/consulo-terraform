// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.psi;

import consulo.annotation.access.RequiredReadAction;
import consulo.document.util.TextRange;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReferenceBase;

public class TfDocReference extends PsiReferenceBase<PsiElement> {

  private final String displayText;

  @RequiredReadAction
  public TfDocReference(PsiElement element) {
    super(element);
    TextRange range;
    if (element.getTextLength() < 2) {
      range = new TextRange(1, 1);
    }
    else {
      range = new TextRange(1, element.getTextLength() - 1);
    }
    displayText = range.substring(element.getText());
  }

  @Override
  @RequiredReadAction
  public PsiElement resolve() {
    return new TfDocumentPsi(getElement(), displayText);
  }
}
