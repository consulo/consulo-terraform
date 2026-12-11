// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.annotation.component.ExtensionImpl;
import consulo.document.util.TextRange;
import consulo.language.impl.ast.LeafElement;
import consulo.language.psi.AbstractElementManipulator;
import consulo.language.util.IncorrectOperationException;

import java.util.Objects;

@ExtensionImpl
public class ILLiteralExpressionManipulator extends AbstractElementManipulator<ILLiteralExpression> {
  @Override
  public ILLiteralExpression handleContentChange(ILLiteralExpression element, TextRange range, String newContent)
    throws IncorrectOperationException {
    StringBuilder replacement = new StringBuilder(range.replace(element.getText(), newContent));
    if (replacement.charAt(0) != '"') replacement.insert(0, '"');
    if (replacement.charAt(replacement.length() - 1) != '"') replacement.append('"');
    ((LeafElement)Objects.requireNonNull(element.getNode().getFirstChildNode())).replaceWithText(replacement.toString());
    return element;
  }

  @Override
  public TextRange getRangeInElement(ILLiteralExpression element) {
    String text = element.getText();
    int start = 0;
    int end = text.length();
    if (text.startsWith("\"")) start++;
    if (text.endsWith("\"")) end--;
    return TextRange.create(start, end);
  }

  @Override
  public Class<ILLiteralExpression> getElementClass() {
    return ILLiteralExpression.class;
  }
}
