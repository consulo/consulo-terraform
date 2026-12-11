// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.codeinsight;

import consulo.application.Application;
import consulo.application.dumb.DumbAware;
import consulo.colorScheme.TextAttributesKey;
import consulo.language.editor.annotation.AnnotationBuilder;
import consulo.language.editor.annotation.AnnotationHolder;
import consulo.language.editor.annotation.Annotator;
import consulo.language.editor.annotation.HighlightSeverity;
import consulo.language.editor.intention.IntentionAction;
import consulo.language.psi.LeafPsiElement;
import consulo.language.psi.PsiElement;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.inspection.TfVARSIncorrectElementInspection;
import org.intellij.terraform.hcl.HCLSyntaxHighlighter;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLForIntro;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.jspecify.annotations.Nullable;

/**
 * Inspired by com.intellij.json.codeinsight.JsonLiteralAnnotator
 */
public class HCLLiteralAnnotator implements Annotator, DumbAware {

  private final boolean DEBUG = Application.get().isUnitTestMode();

  private void addBlockNameAnnotation(AnnotationHolder holder,
                                      LocalizeValue name,
                                      TextAttributesKey textAttributes,
                                      @Nullable IntentionAction unifix) {
    AnnotationBuilder builder;
    if (DEBUG) {
      builder = holder.newAnnotation(HighlightSeverity.INFORMATION, name).textAttributes(textAttributes);
    }
    else {
      builder = holder.newSilentAnnotation(HighlightSeverity.INFORMATION).textAttributes(textAttributes);
    }
    if (unifix != null) {
      builder = builder.newFix(unifix).universal().registerFix();
    }
    builder.create();
  }

  @Override
  public void annotate(PsiElement element, AnnotationHolder holder) {
    if (element instanceof HCLExpression && HCLPsiUtil.isPropertyKey(element)) {
      if (DEBUG) {
        holder.newAnnotation(HighlightSeverity.INFORMATION,
                             HCLLocalize.hclLiteralAnnotatorPropertyKey()).textAttributes(HCLSyntaxHighlighter.HCL_PROPERTY_KEY).create();
      }
      else {
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION).textAttributes(HCLSyntaxHighlighter.HCL_PROPERTY_KEY).create();
      }
    }
    if (element instanceof LeafPsiElement) {
      PsiElement parent = element.getParent();
      if (parent instanceof HCLForIntro) {
        if (element.textMatches("for") || element.textMatches("in")) {
          holder.newSilentAnnotation(HighlightSeverity.INFORMATION).textAttributes(HCLSyntaxHighlighter.HCL_KEYWORD).create();
        }
      }
    }
    if (element instanceof HCLStringLiteral || element instanceof HCLIdentifier) {
      PsiElement parent = element.getParent();
      if (parent instanceof HCLBlock block) {
        HCLElement[] ne = block.getNameElements();
        if (ne.length == 1 && ne[0] == element) {
          if (DEBUG) {
            holder.newAnnotation(HighlightSeverity.INFORMATION,
                                 HCLLocalize.hclLiteralAnnotatorBlockOnlyNameIdentifier())
              .textAttributes(HCLSyntaxHighlighter.HCL_BLOCK_ONLY_NAME_KEY).create();
          }
          else {
            holder.newSilentAnnotation(HighlightSeverity.INFORMATION).textAttributes(HCLSyntaxHighlighter.HCL_BLOCK_ONLY_NAME_KEY).create();
          }
        }
        else {
          for (int i = 0; i < ne.length; i++) {
            if (ne[i] == element) {
              IntentionAction fix;
              if (i != 0 && element instanceof HCLIdentifier) {
                fix = new TfVARSIncorrectElementInspection.ConvertToHCLStringQuickFix(element);
              }
              else {
                fix = null;
              }
              if (i == ne.length - 1) {
                addBlockNameAnnotation(holder, HCLLocalize.hclLiteralAnnotatorBlockNameIdentifier(), HCLSyntaxHighlighter.HCL_BLOCK_NAME_KEY, fix);
              }
              else if (i == 0) {
                addBlockNameAnnotation(holder, HCLLocalize.hclLiteralAnnotatorBlockType1Element(),
                                       HCLSyntaxHighlighter.HCL_BLOCK_FIRST_TYPE_KEY, null);
              }
              else if (i == 1) {
                addBlockNameAnnotation(holder, HCLLocalize.hclLiteralAnnotatorBlockType2Element(), HCLSyntaxHighlighter.HCL_BLOCK_SECOND_TYPE_KEY, fix);
              }
              else {
                addBlockNameAnnotation(holder, HCLLocalize.hclLiteralAnnotatorBlockType3Element(), HCLSyntaxHighlighter.HCL_BLOCK_OTHER_TYPES_KEY, fix);
              }

              break;
            }
          }
        }
      }
    }
  }
}
