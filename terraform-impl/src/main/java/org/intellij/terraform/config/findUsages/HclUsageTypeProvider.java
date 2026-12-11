// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.findUsages;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.psi.PsiElement;
import consulo.usage.UsageType;
import consulo.usage.UsageTypeProvider;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLSelectExpression;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class HclUsageTypeProvider implements UsageTypeProvider {

  @Override
  public @Nullable UsageType getUsageType(PsiElement element) {
    if (!(element instanceof HCLElement)) {
      return null;
    }

    if (element instanceof HCLProperty) return UsageType.WRITE;
    if (element instanceof HCLBlock) return UsageType.READ;
    if (element instanceof HCLExpression
        && element.getParent() instanceof HCLSelectExpression select
        && select.getField() == element) {
      return UsageType.READ;
    }
    return null;
  }
}
