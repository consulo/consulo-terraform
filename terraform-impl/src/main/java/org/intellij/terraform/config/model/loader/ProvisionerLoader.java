// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.ProvisionerType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public abstract class ProvisionerLoader implements VersionedMetadataLoader {
  protected final BaseLoader base;

  protected ProvisionerLoader(BaseLoader base) {
    this.base = base;
  }

  public BaseLoader getBase() {
    return base;
  }

  @Override
  public boolean isSupportedType(String type) {
    return type.equals(Constants.HCL_PROVISIONER_IDENTIFIER);
  }

  @Override
  public void load(LoadContext context, JsonObject json, String fileName) {
    LoadingModel model = context.getModel();
    JsonObject schemas = ExtensionsKt.obj(json, "schemas");
    JsonObject provisioner_schema = schemas != null ? schemas : json;
    String name = TfReusePoolKt.pool(Objects.requireNonNull(ExtensionsKt.string(provisioner_schema, "name")), context);
    JsonObject provisioner = ExtensionsKt.obj(provisioner_schema, "schema");
    if (provisioner == null) {
      TfMetadataLoader.getLOG().warn("No provisioner schema in file '" + fileName + "'");
      return;
    }
    if (model.getLoaded().containsKey("provisioner." + name)) {
      TfMetadataLoader.getLOG().warn("Provisioner '" + name + "' is already loaded from '" + model.getLoaded().get("provisioner." + name) + "'");
      return;
    }
    model.getLoaded().put("provisioner." + name, fileName);
    List<PropertyOrBlockType> properties = new ArrayList<>();
    for (Map.Entry<String, JsonElement> it : provisioner.entrySet()) {
      properties.add(base.parseSchemaElement(context, it, name));
    }
    ProvisionerType info = new ProvisionerType(name, properties);
    model.getProvisioners().add(info);
  }
}
