// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.editor;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import consulo.document.Document;
import consulo.document.util.TextRange;
import consulo.language.Language;
import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.language.editor.folding.CustomFoldingBuilder;
import consulo.language.editor.folding.FoldingDescriptor;
import consulo.language.psi.PsiElement;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@ExtensionImpl
public class HCLFoldingBuilder extends CustomFoldingBuilder implements DumbAware {
  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }

  @Override
  protected boolean isRegionCollapsedByDefault(ASTNode node) {
    return false;
  }

  @Override
  protected void buildLanguageFoldRegions(List<FoldingDescriptor> descriptors, PsiElement root, Document document, boolean quick) {
    collect(root, descriptors, new HashSet<>());
  }

  private void collect(PsiElement element, List<FoldingDescriptor> descriptors, Set<PsiElement> usedComments) {
    ASTNode node = element.getNode();
    IElementType elementType = node.getElementType();
    if (elementType == HCLElementTypes.OBJECT || elementType == HCLElementTypes.BLOCK_OBJECT) {
      if (isSpanMultipleLines(node) && element instanceof HCLObject object) {
        int props = object.getPropertyList().size();
        int blocks = object.getBlockList().size();
        if (props + blocks <= 1) {
          descriptors.add(new FoldingDescriptor(node, node.getTextRange(), null, getCollapsedObjectPlaceholder(object)));
        }
        else {
          descriptors.add(new FoldingDescriptor(node, node.getTextRange()));
        }
      }
    }
    else if (elementType == HCLElementTypes.ARRAY) {
      if (isSpanMultipleLines(node) && element instanceof HCLArray array) {
        if (array.getElements().size() <= 1) {
          descriptors.add(new FoldingDescriptor(node, node.getTextRange(), null, getCollapsedArrayPlaceholder(array)));
        }
        else {
          descriptors.add(new FoldingDescriptor(node, node.getTextRange()));
        }
      }
    }
    else if (elementType == HCLElementTypes.BLOCK_COMMENT) {
      descriptors.add(new FoldingDescriptor(node, node.getTextRange()));
    }
    else if (elementType == HCLElementTypes.LINE_C_COMMENT || elementType == HCLElementTypes.LINE_HASH_COMMENT) {
      if (usedComments.add(element)) {
        if (!isCustomRegionElement(element)) {
          PsiElement end = null;
          PsiElement current = HCLPsiUtil.getNextSiblingNonWhiteSpace(element);
          while (current != null) {
            if (HCLTokenTypes.HCL_LINE_COMMENTS.contains(current.getNode().getElementType())) {
              if (isCustomRegionElement(current)) {
                // Stop current folding
                usedComments.add(current);
                break;
              }
              end = current;
              usedComments.add(current);
              current = HCLPsiUtil.getNextSiblingNonWhiteSpace(current);
              continue;
            }
            break;
          }
          if (end != null) {
            TextRange range = new TextRange(element.getTextRange().getStartOffset(), end.getTextRange().getEndOffset());
            descriptors.add(new FoldingDescriptor(element, range));
          }
        }
      }
    }

    Set<PsiElement> childUsedCommends = new HashSet<>();
    for (PsiElement c : element.getChildren()) {
      collect(c, descriptors, childUsedCommends);
    }
  }

  private String getCollapsedObjectPlaceholder(HCLObject element) {
    return getCollapsedObjectPlaceholder(element, 30);
  }

  private String getCollapsedObjectPlaceholder(HCLObject element, int limit) {
    List<HCLProperty> propertyList = element.getPropertyList();
    List<HCLBlock> blockList = element.getBlockList();
    int props = propertyList.size();
    int blocks = blockList.size();
    if (props + blocks == 0) return "{}";
    else if (props + blocks != 1) return "{...}";

    HCLProperty prop = propertyList.isEmpty() ? null : propertyList.get(0);
    if (prop != null) {
      if (prop.getTextLength() > limit) return "{...}";
      return "{" + prop.getText() + "}";
    }
    HCLBlock bl = blockList.isEmpty() ? null : blockList.get(0);
    if (bl != null) {
      if (bl.getName().length() > limit) return "{...}";
      HCLObject obj = bl.getObject();
      if (obj == null) return "{...}";
      String inner = getCollapsedObjectPlaceholder(obj, limit - (bl.getName().length() + 3));
      return "{" + bl.getName() + " " + inner + "}";
    }
    return "{}";
  }

  private String getCollapsedArrayPlaceholder(HCLArray element) {
    return getCollapsedArrayPlaceholder(element, 30);
  }

  private String getCollapsedArrayPlaceholder(HCLArray element, int limit) {
    List<HCLExpression> vals = element.getElements();
    if (vals.isEmpty()) return "[]";
    if (vals.size() > 1) return "[...]";
    ASTNode node = vals.get(0).getNode();
    if (node.getTextLength() > limit) return "[...]";
    return "[" + node.getText() + "]";
  }

  @Override
  protected String getLanguagePlaceholderText(ASTNode node, TextRange range) {
    IElementType type = node.getElementType();
    if (type == HCLElementTypes.ARRAY) return "[...]";
    if (type == HCLElementTypes.OBJECT) return "{...}";
    if (type == HCLElementTypes.BLOCK_OBJECT) return "{...}";
    if (type == HCLElementTypes.BLOCK_COMMENT) return "/*...*/";
    if (type == HCLElementTypes.LINE_C_COMMENT) return "//...";
    if (type == HCLElementTypes.LINE_HASH_COMMENT) return "#...";
    return "...";
  }

  private static boolean isSpanMultipleLines(ASTNode node) {
    return node.textContains('\n') || node.textContains('\r');
  }
}
