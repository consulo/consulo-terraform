// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

import java.util.Map;

// Object is a collection of named attributes that each have their own type.
// Extra fields allowed.
// E.g. `object({ name=string, age=number })` will match `{ name = "John", age = 52 }` and `{ name = "John", age = 52, extra = true }`
public interface ObjectType extends HclType {
  @Nullable Map<String, @Nullable HclType> getElements();
}
