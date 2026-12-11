// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtilKt;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.SelectExpression;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ILScopeReferenceProvider extends PsiReferenceProvider {
  public static final ILScopeReferenceProvider INSTANCE = new ILScopeReferenceProvider();

  private ILScopeReferenceProvider() {
  }

  @Override
  public PsiReference[] getReferencesByElement(PsiElement element, ProcessingContext context) {
    return getReferencesByElement(element);
  }

  private PsiReference[] getReferencesByElement(PsiElement element) {
    if (!(element instanceof Identifier identifier)) return PsiReference.EMPTY_ARRAY;
    if (ILExpressionBaseKt.getHCLHost(identifier) == null) return PsiReference.EMPTY_ARRAY;

    if (!(element.getParent() instanceof SelectExpression<?> parent)) return PsiReference.EMPTY_ARRAY;
    if (!(parent.getFrom() instanceof Identifier from)) return PsiReference.EMPTY_ARRAY;

    if (from != element) return PsiReference.EMPTY_ARRAY;

    String name = identifier.getName();
    if (Constants.HCL_SELF_IDENTIFIER.equals(name)) {
      return new PsiReference[]{new HCLElementLazyReference<>(identifier, false, (ref, incomplete, fake) -> {
        HCLBlock resource = HCLPsiUtilKt.getHclBlockForSelfContext(ref.getElement());
        if (resource == null) return Collections.emptyList();
        return List.of(resource);
      })};
    }
    if (Constants.HCL_COUNT_IDENTIFIER.equals(name)) {
      return new PsiReference[]{new HCLElementLazyReference<>(identifier, true, (ref, incomplete, fake) -> {
        List<HCLProperty> result = new ArrayList<>(2);
        HCLProperty fromResource = findCount(HCLPsiUtilKt.getResource(ref.getElement()));
        if (fromResource != null) result.add(fromResource);
        HCLProperty fromDataSource = findCount(HCLPsiUtilKt.getDataSource(ref.getElement()));
        if (fromDataSource != null) result.add(fromDataSource);
        return result;
      })};
    }
    return PsiReference.EMPTY_ARRAY;
  }

  private static @Nullable HCLProperty findCount(@Nullable HCLBlock block) {
    if (block == null) return null;
    HCLObject object = block.getObject();
    return object != null ? object.findProperty(Constants.HCL_COUNT_IDENTIFIER) : null;
  }
}
