// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi;

import consulo.language.inject.InjectedLanguageManager;
import consulo.language.pattern.ElementPattern;
import consulo.language.pattern.PatternCondition;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiNamedElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import consulo.logging.Logger;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.jspecify.annotations.Nullable;

public final class UtilKt {
  private UtilKt() {
  }

  public static @Nullable String getNameElementUnquoted(HCLBlock receiver, int i) {
    HCLElement[] elements = receiver.getNameElements();
    if (elements.length < i + 1) return null;
    HCLElement element = elements[i];
    if (element instanceof HCLIdentifier identifier) return identifier.getId().trim();
    if (element instanceof HCLStringLiteral literal) return literal.getValue().trim();
    if (element instanceof PsiNamedElement namedElement) {
      String name = namedElement.getName();
      return name != null ? name.trim() : null;
    }
    return null;
  }

  public static @Nullable String getReferenceName(HCLElement receiver) {
    // For now, consider the name of 'Local' property, 'Variable', 'Data source' and 'Resource'
    if (receiver instanceof HCLProperty property) return property.getName();
    if (receiver instanceof HCLBlock block) {
      if (TfPsiPatterns.VariableRootBlock.accepts(block)) return getNameElementUnquoted(block, 1);
      if (TfPsiPatterns.DataSourceRootBlock.accepts(block) || TfPsiPatterns.ResourceRootBlock.accepts(block)) {
        String type = getNameElementUnquoted(block, 1);
        String name = getNameElementUnquoted(block, 2);
        return type != null && name != null ? type + "." + name : null;
      }
      return null;
    }
    return null;
  }

  public static <T extends PsiElement, Self extends PsiElementPattern<T, Self>> Self afterSiblingSkipping2(PsiElementPattern<T, Self> receiver,
                                                                                                          ElementPattern<?> skip,
                                                                                                          ElementPattern<? extends PsiElement> pattern) {
    return receiver.with(new PatternCondition<T>("afterSiblingSkipping2") {
      @Override
      public boolean accepts(T t, ProcessingContext context) {
        PsiElement o = t.getPrevSibling();
        while (o != null) {
          if (!skip.accepts(o, context)) {
            return pattern.accepts(o, context);
          }
          o = o.getPrevSibling();
        }
        return false;
      }
    });
  }

  public static <T extends BaseExpression, H extends HCLElement, Self extends PsiElementPattern<T, Self>> Self withHCLHost(PsiElementPattern<T, Self> receiver,
                                                                                                                          ElementPattern<? super H> pattern) {
    return receiver.with(new PatternCondition<T>("withHCLHost") {
      @Override
      public boolean accepts(T t, ProcessingContext context) {
        HCLElement host = ILExpressionBaseKt.getHCLHost(t);
        if (host == null) return false;
        return pattern.accepts(host);
      }
    });
  }

  public static boolean isInHCLFileWithInterpolations(PsiElement receiver) {
    PsiFile file = receiver.getContainingFile();
    if (file == null) {
      Logger.getInstance("#org.intellij.terraform.hcl.psi.util").warn("Cannot obtain 'containingFile' for element " + receiver);
      return false;
    }
    if (file.getContainingDirectory() == null) {
      // Probably injected language
      file = InjectedLanguageManager.getInstance(receiver.getProject()).getTopLevelFile(receiver);
    }
    return file instanceof HCLFile hclFile && hclFile.isInterpolationsAllowed();
  }

  public static <T extends PsiElement> @Nullable T getParent(@Nullable PsiElement receiver, Class<T> aClass) {
    return getParent(receiver, aClass, true);
  }

  public static <T extends PsiElement> @Nullable T getParent(@Nullable PsiElement receiver, Class<T> aClass, boolean strict) {
    if (receiver == null) return null;
    return PsiTreeUtil.getParentOfType(receiver, aClass, strict);
  }

  public static <T extends PsiNamedElement> String getNameOrText(T receiver) {
    String name = receiver.getName();
    return name != null ? name : receiver.getText();
  }
}
