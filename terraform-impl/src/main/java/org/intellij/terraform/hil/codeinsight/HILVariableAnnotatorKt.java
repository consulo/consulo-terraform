// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.codeinsight;

import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.SelectExpression;
import org.intellij.terraform.hil.psi.ILSelectFromSomethingReferenceProviderKt;

public final class HILVariableAnnotatorKt {
  private HILVariableAnnotatorKt() {
  }

  public static boolean isScopeElementReference(Identifier element, SelectExpression<?> parent) {
    if (!(ILSelectFromSomethingReferenceProviderKt.getGoodLeftElement(parent, element, false) instanceof Identifier left)) return false;
    if (!(left.getParent() instanceof SelectExpression<?> lp)) return false;
    return (left == lp.getFrom()) && TfCompletionUtil.Scopes.contains(left.getName());
  }

  public static boolean isResourceInstanceReference(Identifier element, SelectExpression<?> parent) {
    if (!(ILSelectFromSomethingReferenceProviderKt.getGoodLeftElement(parent, element, false) instanceof Identifier left)) return false;
    if (!(left.getParent() instanceof SelectExpression<?> lp)) return false;
    return (left == lp.getFrom()) && !TfCompletionUtil.Scopes.contains(left.getName());
  }

  public static boolean isResourcePropertyReference(Identifier element, SelectExpression<?> parent) {
    // TODO: Improve. Somehow. See ILSelectFromSomethingReferenceProvider
    // Since this function called after another two, other variants are already used
    if (!(parent.getFrom() instanceof SelectExpression<?>)) return false;
    BaseExpression left = ILSelectFromSomethingReferenceProviderKt.getGoodLeftElement(parent, element);
    return left instanceof Identifier;
  }
}
