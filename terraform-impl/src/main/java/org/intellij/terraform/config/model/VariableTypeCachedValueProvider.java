// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import consulo.application.util.CachedValueProvider;
import org.intellij.terraform.config.inspection.TypeSpecificationValidator;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.jspecify.annotations.Nullable;

public class VariableTypeCachedValueProvider implements CachedValueProvider<HclType> {
  private final HCLExpression expression;

  public VariableTypeCachedValueProvider(HCLExpression expression) {
    this.expression = expression;
  }

  @Override
  public @Nullable Result<HclType> compute() {
    if (!expression.isValid()) {
      return Result.create(null, expression);
    }
    HclType type = new TypeSpecificationValidator(null, true).getType(expression);
    return Result.create(type, expression);
  }
}
