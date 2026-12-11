// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

import com.google.gson.JsonElement;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.jspecify.annotations.Nullable;

import java.util.Map;

public interface BaseLoader {
  String getVersion();

  PropertyOrBlockType parseSchemaElement(LoadContext context, Map.Entry<String, JsonElement> entry, String fqnPrefix);

  PropertyOrBlockType parseSchemaElement(LoadContext context, String name, @Nullable Object value, String fqnPrefix);

  HclType parseType(LoadContext context, @Nullable String string);
}
