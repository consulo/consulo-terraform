// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.codeinsight;

import consulo.application.Application;
import consulo.application.dumb.DumbAware;
import consulo.colorScheme.TextAttributesKey;
import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.language.ast.TokenSet;
import consulo.language.editor.annotation.AnnotationHolder;
import consulo.language.editor.annotation.Annotator;
import consulo.language.editor.annotation.HighlightSeverity;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLForObjectExpression;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.ProviderDefinedFunction;
import org.intellij.terraform.hcl.psi.common.SelectExpression;
import org.intellij.terraform.hil.HILElementTypes;
import org.intellij.terraform.hil.HILSyntaxHighlighter;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.jspecify.annotations.Nullable;

public class HILVariableAnnotator implements Annotator, DumbAware {
  private final boolean DEBUG = Application.get().isUnitTestMode();

  private final TokenSet ellipsis = TokenSet.create(HILElementTypes.OP_ELLIPSIS, HCLElementTypes.OP_ELLIPSIS);
  private final TokenSet commas = TokenSet.create(HILElementTypes.COMMA, HCLElementTypes.COMMA);
  private final TokenSet rParens = TokenSet.create(HILElementTypes.R_PAREN, HCLElementTypes.R_PAREN);

  private static @Nullable IElementType elementType(@Nullable PsiElement element) {
    if (element == null) return null;
    ASTNode node = element.getNode();
    return node != null ? node.getElementType() : null;
  }

  @Override
  public void annotate(PsiElement element, AnnotationHolder holder) {
    if (ellipsis.contains(elementType(element))) {
      if (element.getParent() instanceof HCLForObjectExpression) {
        return;
      }
      if (commas.contains(elementType(PsiTreeUtil.skipWhitespacesAndCommentsBackward(element)))) {
        holder.newAnnotation(HighlightSeverity.ERROR, HCLLocalize.hilVariableAnnotatorExpressionStartExpected()).create();
      }
      else if (!rParens.contains(elementType(PsiTreeUtil.skipWhitespacesAndCommentsForward(element)))) {
        holder.newAnnotation(HighlightSeverity.ERROR,
                             HCLLocalize.hilVariableAnnotatorExpandedFunctionArgumentMustBeImmediatelyFollowedByClosingParentheses()).create();
      }
      return;
    }

    if (isProviderDefinedFunction(element, holder)) {
      return;
    }

    if (!(element instanceof BaseExpression baseExpression)) return;
    HCLElement host = ILExpressionBaseKt.getHCLHost(baseExpression);
    if (host == null) return;
    PsiFile hostFile = host.getContainingFile();
    if (!(hostFile instanceof HCLFile hclFile) || !hclFile.isInterpolationsAllowed()) return;

    if (!(element instanceof Identifier identifier)) return;
    PsiElement parent = element.getParent();
    if (parent instanceof SelectExpression<?> select) {
      if (select.getFrom() == element) {
        annotateLeftmostInSelection(identifier, holder);
      }
      else if (HILVariableAnnotatorKt.isScopeElementReference(identifier, select)) {
        createInfo(holder, "scope value reference", HILSyntaxHighlighter.TIL_PROPERTY_REFERENCE);
      }
      else if (HILVariableAnnotatorKt.isResourceInstanceReference(identifier, select)) {
        createInfo(holder, "resource instance reference", HILSyntaxHighlighter.TIL_RESOURCE_INSTANCE_REFERENCE);
      }
      else if (HILVariableAnnotatorKt.isResourcePropertyReference(identifier, select)) {
        createInfo(holder, "property reference", HILSyntaxHighlighter.TIL_PROPERTY_REFERENCE);
      }
    }
  }

  private void createInfo(AnnotationHolder holder, String debug, TextAttributesKey textAttributesKey) {
    if (DEBUG) {
      holder.newAnnotation(HighlightSeverity.INFORMATION, debug).textAttributes(textAttributesKey).create();
    }
    else {
      holder.newSilentAnnotation(HighlightSeverity.INFORMATION).textAttributes(textAttributesKey).create();

    }
  }

  private void annotateLeftmostInSelection(Identifier element, AnnotationHolder holder) {
    if (TfCompletionUtil.Scopes.contains(element.getName())) {
      createInfo(holder, "global scope", HILSyntaxHighlighter.TIL_PREDEFINED_SCOPE);
    }
    else {
      createInfo(holder, "resource type reference", HILSyntaxHighlighter.TIL_RESOURCE_TYPE_REFERENCE);
    }
  }

  private boolean isProviderDefinedFunction(PsiElement element, AnnotationHolder holder) {
    if (!(element.getParent() instanceof ProviderDefinedFunction<?> parent)) return false;
    if (!(element instanceof Identifier) || parent.getKeyword() != element) return false;

    if (!Constants.HCL_PROVIDER_IDENTIFIER.equals(element.getText())) {
      holder.newAnnotation(HighlightSeverity.ERROR, HCLLocalize.hilAnnotatorProviderDefinedFunctionKeyword()).create();
      return true;
    }
    return false;
  }
}
