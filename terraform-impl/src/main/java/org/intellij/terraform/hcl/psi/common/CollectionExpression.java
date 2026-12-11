// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.common;

import java.util.List;

public interface CollectionExpression<T extends BaseExpression> extends BaseExpression {
  List<T> getElements();
}
