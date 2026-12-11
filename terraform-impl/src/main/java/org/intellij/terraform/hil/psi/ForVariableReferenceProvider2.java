// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.hcl.psi.HCLForExpression;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hil.patterns.HILPatterns;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;

import java.util.Objects;

public class ForVariableReferenceProvider2 extends PsiReferenceProvider {
  @Override
  public PsiReference[] getReferencesByElement(PsiElement id, ProcessingContext context) {
    if (!(id instanceof Identifier identifier)) return PsiReference.EMPTY_ARRAY;
    if (ILExpressionBaseKt.getHCLHost(identifier) == null) return PsiReference.EMPTY_ARRAY;
    if (!HILPatterns.InsideForExpressionBody.accepts(id)) return PsiReference.EMPTY_ARRAY;
    HCLForExpression forExpr = ForVariableReferenceProvider2Kt.forDeclarationForIdentifier(identifier);
    if (forExpr == null) return PsiReference.EMPTY_ARRAY;
    for (HCLIdentifier it : ForVariableReferenceProvider2Kt.getIdentifiers(forExpr.getIntro())) {
      if (Objects.equals(it.getName(), identifier.getName())) {
        return new PsiReference[]{new ForVariableDirectReference(identifier)};
      }
    }
    return PsiReference.EMPTY_ARRAY;
  }
}
