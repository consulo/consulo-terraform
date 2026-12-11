// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.findUsages;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.psi.PsiElement;
import consulo.usage.UsageType;
import consulo.usage.UsageTypeProvider;
import org.intellij.terraform.hil.psi.ILExpression;
import org.intellij.terraform.hil.psi.ILLiteralExpression;
import org.intellij.terraform.hil.psi.ILProperty;
import org.intellij.terraform.hil.psi.ILSelectExpression;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class HILUsageTypeProvider implements UsageTypeProvider {

  @Override
  public @Nullable UsageType getUsageType(PsiElement element) {
    if (element instanceof ILExpression) {
      PsiElement parent = element.getParent();
      if (parent instanceof ILSelectExpression select) {
        if (select.getField() == element) {
          return UsageType.READ;
        }
      }
      if (element instanceof ILLiteralExpression) {
        return UsageType.LITERAL_USAGE;
      }
    }
    if (element instanceof ILProperty) {
      return UsageType.WRITE;
    }
    return null;
  }
}
