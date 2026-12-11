// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi;

import consulo.annotation.component.ExtensionImpl;
import consulo.document.util.TextRange;
import consulo.language.psi.AbstractElementManipulator;
import consulo.language.util.IncorrectOperationException;
import org.intellij.terraform.hcl.psi.impl.HCLQuoter;
import org.intellij.terraform.hcl.psi.impl.HCLStringLiteralMixin;

@ExtensionImpl
public class HCLStringLiteralManipulator extends AbstractElementManipulator<HCLStringLiteralMixin> {
  @Override
  public HCLStringLiteralMixin handleContentChange(HCLStringLiteralMixin element, TextRange range, String newContent)
    throws IncorrectOperationException {
    String escaped = HCLQuoter.escape(newContent, UtilKt.isInHCLFileWithInterpolations(element));
    String replacement = range.replace(element.getText(), escaped);
    return element.updateText(replacement);
  }

  @Override
  public TextRange getRangeInElement(HCLStringLiteralMixin element) {
    if (element.getTextLength() == 0) return TextRange.EMPTY_RANGE;
    else if (element.getTextLength() == 1) return new TextRange(0, element.getTextLength());
    return new TextRange(1, element.getTextLength() - 1);
  }

  @Override
  public Class<HCLStringLiteralMixin> getElementClass() {
    return HCLStringLiteralMixin.class;
  }
}
