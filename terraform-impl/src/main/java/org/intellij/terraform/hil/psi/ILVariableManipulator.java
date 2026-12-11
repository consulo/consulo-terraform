// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.annotation.component.ExtensionImpl;
import consulo.document.util.TextRange;
import consulo.language.psi.AbstractElementManipulator;
import consulo.language.util.IncorrectOperationException;

@ExtensionImpl
public class ILVariableManipulator extends AbstractElementManipulator<ILVariable> {
  @Override
  public ILVariable handleContentChange(ILVariable element, TextRange range, String newContent) throws IncorrectOperationException {
    String replacement = range.replace(element.getText(), newContent);
    return (ILVariable)element.setName(replacement);
  }

  @Override
  public Class<ILVariable> getElementClass() {
    return ILVariable.class;
  }
}
