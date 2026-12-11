// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.application.progress.ProgressManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiPolyVariantReference;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceBase;
import consulo.language.psi.ResolveResult;
import consulo.util.collection.SmartList;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.IndexSelectExpression;
import org.intellij.terraform.hcl.psi.common.LiteralExpression;
import org.intellij.terraform.hcl.psi.common.SelectExpression;
import org.intellij.terraform.hil.inspection.PsiFakeAwarePolyVariantReference;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class ILSelectFromSomethingReferenceProviderKt {
  private ILSelectFromSomethingReferenceProviderKt() {
  }

  public static @Nullable PsiReference getBypassReference(PsiElement element, @Nullable PsiReference reference) {
    if (reference == null) {
      return null;
    }
    else if (reference instanceof HCLElementLazyReferenceBase<?> lazyReference) {
      return new HCLElementLazyReference<>(element, lazyReference.isSoft(), (ref, incomplete, fake) -> lazyReference.resolve(incomplete, fake));
    }
    else if (reference instanceof PsiPolyVariantReference polyReference) {
      return new PsiReferenceBase.Poly<>(element, polyReference.isSoft()) {
        @Override
        public ResolveResult[] multiResolve(boolean incompleteCode) {
          return polyReference.multiResolve(incompleteCode);
        }
      };
    }
    else {
      return new PsiReferenceBase<>(element, reference.isSoft()) {
        @Override
        public @Nullable PsiElement resolve() {
          return reference.resolve();
        }
      };
    }
  }

  public static @Nullable String getSelectFieldText(BaseExpression expression) {
    if (expression instanceof LiteralExpression literal) return literal.getUnquotedText();
    if (expression instanceof Identifier identifier) return identifier.getName();
    return null;
  }

  public static SmartList<PsiElement> resolve(PsiReference reference, boolean incompleteCode, boolean fake) {
    ProgressManager.checkCanceled();
    SmartList<PsiElement> resolved = new SmartList<>();
    if (reference instanceof PsiFakeAwarePolyVariantReference fakeAware) {
      for (ResolveResult result : fakeAware.multiResolve(incompleteCode, fake)) {
        PsiElement element = result.getElement();
        if (element != null) resolved.add(element);
      }
    }
    else if (reference instanceof PsiPolyVariantReference poly) {
      for (ResolveResult result : poly.multiResolve(incompleteCode)) {
        PsiElement element = result.getElement();
        if (element != null) resolved.add(element);
      }
    }
    else {
      PsiElement element = reference.resolve();
      if (element != null) resolved.add(element);
    }
    return resolved;
  }

  public static @Nullable BaseExpression getGoodLeftElement(SelectExpression<?> select, BaseExpression right) {
    return getGoodLeftElement(select, right, true);
  }

  public static @Nullable BaseExpression getGoodLeftElement(SelectExpression<?> select, BaseExpression right, boolean skipStars) {
    if (select instanceof IndexSelectExpression && Objects.equals(select.getField(), right)) return null;
    // select = left.right
    BaseExpression left = select.getFrom();
    if (left instanceof IndexSelectExpression<?> indexSelect) {
      left = indexSelect.getFrom();
    }
    if (left instanceof SelectExpression<?> leftSelect) {
      // left = from.middle
      BaseExpression middle = leftSelect.getField();
      BaseExpression from = leftSelect.getFrom();
      if (from instanceof SelectExpression<?> fromSelect && middle != null && skipStars) {
        String text = getSelectFieldText(middle);
        if (text != null && isStarOrNumber(text)) {
          // left == from.*
          // from == X.Y
          // select = X.Y.*.right
          // Y == from.field
          return fromSelect.getField();
        }
      }
      return middle;
    }

    if (left != right) return left;
    // TODO: Investigate is that enough
    return null;
  }

  public static boolean isStarOrNumber(String text) {
    if (text.equals("*")) return true;
    try {
      Integer.parseInt(text);
      return true;
    }
    catch (NumberFormatException e) {
      return false;
    }
  }
}
