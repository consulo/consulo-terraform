// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

import com.google.gson.JsonObject;

public interface VersionedMetadataLoader {
  boolean isSupportedVersion(String version);

  boolean isSupportedType(String type);

  void load(LoadContext context, JsonObject json, String fileName);
}
