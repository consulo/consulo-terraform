// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi;

import consulo.annotation.component.ExtensionImpl;
import consulo.document.util.TextRange;
import consulo.language.psi.AbstractElementManipulator;
import consulo.language.util.IncorrectOperationException;
import org.intellij.terraform.hcl.psi.impl.HCLIdentifierMixin;

@ExtensionImpl
public class HCLIdentifierManipulator extends AbstractElementManipulator<HCLIdentifierMixin> {
  @Override
  public HCLIdentifierMixin handleContentChange(HCLIdentifierMixin element, TextRange range, String newContent) throws IncorrectOperationException {
    String replacement = range.replace(element.getText(), newContent);
    element.setName(replacement);
    return element;
  }

  @Override
  public Class<HCLIdentifierMixin> getElementClass() {
    return HCLIdentifierMixin.class;
  }
}
