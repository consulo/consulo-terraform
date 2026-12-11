// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.formatter;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import consulo.document.Document;
import consulo.language.Language;
import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.language.ast.TokenSet;
import consulo.language.editor.folding.FoldingBuilderEx;
import consulo.language.editor.folding.FoldingDescriptor;
import consulo.language.psi.PsiElement;
import org.intellij.terraform.hil.HILElementTypes;
import org.intellij.terraform.hil.HILLanguage;

import java.util.ArrayList;
import java.util.List;

@ExtensionImpl
public class HILFoldingBuilder extends FoldingBuilderEx implements DumbAware {
  private static final TokenSet Accepted =
    TokenSet.create(HILElementTypes.IL_PARENTHESIZED_EXPRESSION, HILElementTypes.IL_PARAMETER_LIST, HILElementTypes.IL_EXPRESSION_HOLDER);

  @Override
  public boolean isCollapsedByDefault(ASTNode node) {
    return false;
  }

  @Override
  public FoldingDescriptor[] buildFoldRegions(PsiElement root, Document document, boolean quick) {
    List<FoldingDescriptor> descriptors = new ArrayList<>();
    collect(root.getNode(), document, descriptors);
    return descriptors.toArray(FoldingDescriptor.EMPTY);
  }

  private void collect(ASTNode node, Document document, List<FoldingDescriptor> descriptors) {
    if (Accepted.contains(node.getElementType()) && node.getTextLength() > 5) {
      descriptors.add(new FoldingDescriptor(node, node.getTextRange()));
    }
    for (ASTNode c : node.getChildren(null)) {
      collect(c, document, descriptors);
    }
  }

  @Override
  public String getPlaceholderText(ASTNode node) {
    IElementType type = node.getElementType();
    if (type == HILElementTypes.IL_PARENTHESIZED_EXPRESSION) return "(...)";
    if (type == HILElementTypes.IL_PARAMETER_LIST) return "(...)";
    if (type == HILElementTypes.IL_EXPRESSION_HOLDER) return "${...}";
    return "...";
  }

  @Override
  public Language getLanguage() {
    return HILLanguage.INSTANCE;
  }
}
