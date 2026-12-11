// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.psi;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hil.psi.HCLElementLazyReference;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class MapVariableIndexReferenceProvider extends PsiReferenceProvider {
  public static final MapVariableIndexReferenceProvider INSTANCE = new MapVariableIndexReferenceProvider();

  private MapVariableIndexReferenceProvider() {
  }

  @Override
  @RequiredReadAction
  public PsiReference[] getReferencesByElement(PsiElement element, ProcessingContext context) {
    if (!(element instanceof HCLElement hclElement)) return PsiReference.EMPTY_ARRAY;
    if (!(element instanceof HCLIdentifier) && !(element instanceof HCLStringLiteral)) return PsiReference.EMPTY_ARRAY;

    if (!HCLPsiUtil.isPropertyKey(element)) return PsiReference.EMPTY_ARRAY;

    if (!(Objects.requireNonNull(element.getParent()).getParent() instanceof HCLObject pObj)) return PsiReference.EMPTY_ARRAY;

    if (!(pObj.getParent() instanceof HCLProperty)) return PsiReference.EMPTY_ARRAY;

    HCLElementLazyReference<HCLElement> subReference = new HCLElementLazyReference<>(hclElement, true, (ref, incomplete, includeFake) -> {
      HCLElement refElement = ref.getElement();
      PsiElement p1 = refElement.getParent();
      PsiElement p2 = p1 != null ? p1.getParent() : null;
      PsiElement p3 = p2 != null ? p2.getParent() : null;
      if (!(p3 instanceof HCLProperty property)) {
        return Collections.<PsiElement>emptyList();
      }
      String value = property.getName();
      List<Variable> variables = ExtensionsKt.getTerraformModule(refElement).findVariables(value);
      List<HCLObject> defaults = new ArrayList<>();
      for (Variable variable : variables) {
        if (variable.getDefault() instanceof HCLObject obj) {
          defaults.add(obj);
        }
      }
      List<PsiElement> result = new ArrayList<>();
      if (incomplete) {
        for (HCLObject obj : defaults) {
          result.addAll(obj.getPropertyList());
        }
      }
      else {
        String name = refElement.getName();
        if (name == null) return Collections.<PsiElement>emptyList();
        for (HCLObject obj : defaults) {
          HCLProperty found = obj.findProperty(name);
          if (found != null) result.add(found);
        }
      }
      return result;
    });
    return new PsiReference[]{subReference};
  }
}
