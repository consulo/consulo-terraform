// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import com.intellij.terraform.template.TftplFileViewProvider;
import com.intellij.terraform.template.model.TftplVariable;
import com.intellij.terraform.template.psi.TftplFile;
import consulo.annotation.access.RequiredReadAction;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.pattern.ElementPattern;
import consulo.language.pattern.PatternCondition;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiLanguageInjectionHost;
import consulo.language.psi.PsiUtilCore;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.hil.HILElementTypes;
import org.intellij.terraform.hil.psi.ILExpressionHolder;
import org.intellij.terraform.hil.psi.ILVariable;
import org.intellij.terraform.hil.psi.template.TftplLanguage;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;
import java.util.Objects;

public final class TftplTemplateVariableSearchUtilsKt {
  public static final double HIGH_COMPLETION_PRIORITY = 100.0;

  public static final ElementPattern<PsiElement> hilVariablePattern =
    PlatformPatterns.or(
      createHilVariablePattern(it -> isTemplateFileElement(it) || isInjectedHil(it)),
      isRightAfterControlKeyword()
    );

  private TftplTemplateVariableSearchUtilsKt() {
  }

  @RequiredReadAction
  public static @Nullable PsiElement translateToTemplateLanguageElement(PsiElement position) {
    TftplFileViewProvider viewProvider = getTemplateFileViewProvider(position);
    if (viewProvider == null) return null;
    int offsetInFile = computeAbsoluteOffsetInFile(position);
    return viewProvider.findElementAt(offsetInFile, TftplLanguage.INSTANCE);
  }

  @RequiredReadAction
  private static int computeAbsoluteOffsetInFile(PsiElement position) {
    PsiLanguageInjectionHost injectionHost = InjectedLanguageManager.getInstance(position.getProject()).getInjectionHost(position);
    int injectionHostStartOffsetIfAny = injectionHost != null ? injectionHost.getTextRange().getStartOffset() : 0;
    int elementUnderCaretOffset = position.getTextRange().getStartOffset();
    return elementUnderCaretOffset + injectionHostStartOffsetIfAny;
  }

  public static @Nullable TftplFileViewProvider getTemplateFileViewProvider(PsiElement element) {
    PsiFile topLevelFile = InjectedLanguageManager.getInstance(element.getProject()).getTopLevelFile(element);
    return topLevelFile != null && topLevelFile.getViewProvider() instanceof TftplFileViewProvider provider ? provider : null;
  }

  public static boolean isTemplateFileElement(PsiElement psiElement) {
    return psiElement.getContainingFile() instanceof TftplFile;
  }

  public static boolean isInjectedHil(PsiElement psiElement) {
    return InjectedLanguageManager.getInstance(psiElement.getProject()).isInjectedFragment(Objects.requireNonNull(psiElement.getContainingFile()));
  }

  public static PsiElementPattern.Capture<PsiElement> createHilVariablePattern() {
    return createHilVariablePattern(it -> true);
  }

  public static PsiElementPattern.Capture<PsiElement> createHilVariablePattern(Predicate<PsiElement> test) {
    return PlatformPatterns.psiElement(HILElementTypes.ID)
      .withParent(ILVariable.class)
      .withSuperParent(2, ILExpressionHolder.class)
      .with(new PatternCondition<PsiElement>("isVariableWithoutSiblings") {
        @Override
        public boolean accepts(PsiElement element, @Nullable ProcessingContext context) {
          return test.test(element)
                 && PsiUtilCore.getElementType(PsiTreeUtil.prevCodeLeaf(element)) == HILElementTypes.INTERPOLATION_START
                 && PsiUtilCore.getElementType(PsiTreeUtil.nextCodeLeaf(element)) == HILElementTypes.R_CURLY;
        }
      });
  }

  public static PsiElementPattern.Capture<PsiElement> createPattern() {
    return createPattern(it -> true);
  }

  public static PsiElementPattern.Capture<PsiElement> createPattern(Predicate<PsiElement> test) {
    return PlatformPatterns.psiElement()
      .with(new PatternCondition<PsiElement>("commonHilElementPattern") {
        @Override
        public boolean accepts(PsiElement element, @Nullable ProcessingContext context) {
          return test.test(element);
        }
      });
  }

  private static PsiElementPattern.Capture<PsiElement> isRightAfterControlKeyword() {
    return PlatformPatterns.psiElement(HILElementTypes.ID)
      .with(new PatternCondition<PsiElement>("isRightAfterControlKeyword") {
        @Override
        public boolean accepts(PsiElement element, @Nullable ProcessingContext context) {
          var previousElementType = PsiUtilCore.getElementType(PsiTreeUtil.prevCodeLeaf(element));
          return previousElementType == HILElementTypes.IN_KEYWORD || previousElementType == HILElementTypes.IF_KEYWORD;
        }
      });
  }

  public static LookupElementBuilder createVariableLookupSkeleton(TftplVariable variable) {
    return LookupElementBuilder.create(variable.getName())
      .withTypeText(variable.getType().getPresentableName())
      .withIcon(variable.getType().getIcon())
      .withPsiElement(variable.getNavigationElement());
  }
}
