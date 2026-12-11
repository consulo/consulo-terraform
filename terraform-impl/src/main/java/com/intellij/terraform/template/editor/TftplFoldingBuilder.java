// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import com.intellij.terraform.template.psi.TftplVisitor;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import consulo.document.Document;
import consulo.document.util.TextRange;
import consulo.language.Language;
import consulo.language.ast.ASTNode;
import consulo.language.editor.folding.FoldingBuilder;
import consulo.language.editor.folding.FoldingDescriptor;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiRecursiveVisitor;
import org.intellij.terraform.hil.psi.ElseCondition;
import org.intellij.terraform.hil.psi.EndFor;
import org.intellij.terraform.hil.psi.EndIf;
import org.intellij.terraform.hil.psi.ILTemplateForBlockExpression;
import org.intellij.terraform.hil.psi.ILTemplateIfBlockExpression;
import org.intellij.terraform.hil.psi.template.TftplLanguage;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@ExtensionImpl
public class TftplFoldingBuilder implements FoldingBuilder, DumbAware {

  @Override
  @RequiredReadAction
  public FoldingDescriptor[] buildFoldRegions(ASTNode node, Document document) {
    List<FoldingDescriptor> result = new ArrayList<>();

    Objects.requireNonNull(node.getPsi()).accept(new MyVisitor(result));

    return result.toArray(FoldingDescriptor.EMPTY);
  }

  private static final class MyVisitor extends TftplVisitor implements PsiRecursiveVisitor {
    private final List<FoldingDescriptor> result;

    private MyVisitor(List<FoldingDescriptor> result) {
      this.result = result;
    }

    @Override
    public void visitElement(PsiElement element) {
      super.visitElement(element);
      element.acceptChildren(this);
    }

    @Override
    @RequiredReadAction
    public void visitILTemplateForBlockExpression(ILTemplateForBlockExpression forBlock) {
      int forLoopStartOffset = forBlock.getTextRange().getStartOffset();
      EndFor endFor = forBlock.getEndFor();
      if (endFor != null) {
        int forLoopEndOffset = endFor.getTextRange().getEndOffset();
        addFoldingRegion(forBlock.getNode(), forLoopStartOffset, forLoopEndOffset, result);
      }
      super.visitILTemplateForBlockExpression(forBlock);
    }

    @Override
    @RequiredReadAction
    public void visitILTemplateIfBlockExpression(ILTemplateIfBlockExpression ifBlock) {
      ElseCondition elseBranchOrNull = ifBlock.getElseCondition();
      EndIf endIf = ifBlock.getEndIf();

      int ifBranchStartOffset = ifBlock.getTextRange().getStartOffset();
      int ifBranchEndOffset = elseBranchOrNull != null ? elseBranchOrNull.getTextRange().getStartOffset()
                                                       : endIf != null ? endIf.getTextRange().getEndOffset()
                                                                       : ifBlock.getTextRange().getEndOffset();
      addFoldingRegion(ifBlock.getNode(), ifBranchStartOffset, ifBranchEndOffset, result);

      if (elseBranchOrNull != null) {
        int elseBranchStartOffset = elseBranchOrNull.getTextRange().getStartOffset();
        int elseBranchEndOffset = endIf != null ? endIf.getTextRange().getEndOffset()
                                                : ifBlock.getTextRange().getEndOffset();
        addFoldingRegion(ifBlock.getNode(), elseBranchStartOffset, elseBranchEndOffset, result);
      }

      super.visitILTemplateIfBlockExpression(ifBlock);
    }
  }

  private static void addFoldingRegion(ASTNode node, int startOffset, int endOffset, List<FoldingDescriptor> result) {
    if (endOffset <= startOffset) return;
    TextRange blockRange = TextRange.create(startOffset, endOffset);
    if (!blockRange.isEmpty()) {
      result.add(new FoldingDescriptor(
        node,
        blockRange,
        null,
        " ... ",
        false,
        Collections.emptySet()));
    }
  }

  @Override
  @RequiredReadAction
  public @Nullable String getPlaceholderText(ASTNode node) {
    return null;
  }

  @Override
  @RequiredReadAction
  public boolean isCollapsedByDefault(ASTNode node) {
    return false;
  }

  @Override
  public Language getLanguage() {
    return TftplLanguage.INSTANCE;
  }
}
