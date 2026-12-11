// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.intellij.terraform.config.model.BackendType;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.PropertyOrBlockType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public abstract class BackendLoader implements VersionedMetadataLoader {
  protected final BaseLoader base;

  protected BackendLoader(BaseLoader base) {
    this.base = base;
  }

  public BaseLoader getBase() {
    return base;
  }

  @Override
  public boolean isSupportedType(String type) {
    return type.equals("backend");
  }

  @Override
  public void load(LoadContext context, JsonObject json, String fileName) {
    JsonObject schemas = ExtensionsKt.obj(json, "schemas");
    JsonObject backend_schema = schemas != null ? schemas : json;
    LoadingModel model = context.getModel();
    String name = TfReusePoolKt.pool(Objects.requireNonNull(ExtensionsKt.string(backend_schema, "name")), context);
    JsonObject backend = ExtensionsKt.obj(backend_schema, "schema");
    if (backend == null) {
      TfMetadataLoader.getLOG().warn("No backend schema in file '" + fileName + "'");
      return;
    }
    if (model.getLoaded().containsKey("backend." + name)) {
      TfMetadataLoader.getLOG().warn("Backend '" + name + "' is already loaded from '" + model.getLoaded().get("backend." + name) + "'");
      return;
    }
    model.getLoaded().put("backend." + name, fileName);
    List<PropertyOrBlockType> properties = new ArrayList<>();
    for (Map.Entry<String, JsonElement> it : backend.entrySet()) {
      properties.add(base.parseSchemaElement(context, it, name));
    }
    BackendType info = new BackendType(name, properties);
    model.getBackends().add(info);
  }
}
