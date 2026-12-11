// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.psi.PsiLanguageInjectionHost;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ILExpressionBaseKt {
  private ILExpressionBaseKt() {
  }

  public static @Nullable HCLElement getHCLHost(BaseExpression receiver) {
    if (receiver instanceof HCLElement hclElement) {
      return hclElement;
    }
    PsiLanguageInjectionHost host = InjectedLanguageManager.getInstance(receiver.getProject()).getInjectionHost(receiver);
    return host instanceof HCLElement hclHost ? hclHost : null;
  }
}
