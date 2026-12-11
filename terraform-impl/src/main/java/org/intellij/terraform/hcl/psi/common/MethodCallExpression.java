// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.common;

import org.jspecify.annotations.Nullable;

public interface MethodCallExpression<T extends BaseExpression> extends BaseExpression {
  T getCallee();

  ParameterList<T> getParameterList();

  default @Nullable Identifier getMethod() {
    T callee = getCallee();
    return callee instanceof Identifier identifier ? identifier : null;
  }
}
