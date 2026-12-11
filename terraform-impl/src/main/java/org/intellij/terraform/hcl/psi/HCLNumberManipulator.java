// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi;

import consulo.annotation.component.ExtensionImpl;
import consulo.document.util.TextRange;
import consulo.language.ast.ASTNode;
import consulo.language.impl.ast.LeafElement;
import consulo.language.psi.AbstractElementManipulator;
import consulo.language.util.IncorrectOperationException;
import java.util.Objects;

@ExtensionImpl
public class HCLNumberManipulator extends AbstractElementManipulator<HCLNumberLiteral> {
  @Override
  public HCLNumberLiteral handleContentChange(HCLNumberLiteral element, TextRange range, String newContent) throws IncorrectOperationException {
    String replacement = range.replace(element.getText(), newContent);
    ASTNode node = Objects.requireNonNull(element.getFirstChild()).getNode();
    assert node instanceof LeafElement;
    ((LeafElement)node).replaceWithText(replacement);
    return element;
  }

  @Override
  public Class<HCLNumberLiteral> getElementClass() {
    return HCLNumberLiteral.class;
  }
}
