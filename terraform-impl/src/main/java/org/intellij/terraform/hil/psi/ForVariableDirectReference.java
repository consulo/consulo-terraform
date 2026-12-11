// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLForExpression;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.common.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class ForVariableDirectReference extends HCLElementLazyReferenceBase<Identifier> {
  public ForVariableDirectReference(Identifier id) {
    super(id, false);
  }

  @Override
  public List<HCLElement> resolve(boolean incompleteCode, boolean includeFake) {
    HCLForExpression forExpr = ForVariableReferenceProvider2Kt.forDeclarationForIdentifier(getElement());
    if (forExpr == null) return Collections.emptyList();
    List<HCLElement> result = new ArrayList<>();
    for (HCLIdentifier it : ForVariableReferenceProvider2Kt.getIdentifiers(forExpr.getIntro())) {
      if (Objects.equals(it.getName(), getElement().getName())) {
        result.add(it);
      }
    }
    return result;
  }
}
