// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.model.*;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public abstract class ProviderLoader implements VersionedMetadataLoader {
  protected final BaseLoader base;

  protected ProviderLoader(BaseLoader base) {
    this.base = base;
  }

  public BaseLoader getBase() {
    return base;
  }

  @Override
  public boolean isSupportedType(String type) {
    return type.equals("provider");
  }

  @Override
  public void load(LoadContext context, JsonObject json, String fileName) {
    LoadingModel model = context.getModel();
    String name = TfReusePoolKt.pool(Objects.requireNonNull(ExtensionsKt.string(json, "name")), context);
    JsonObject provider = ExtensionsKt.obj(json, "provider");
    if (provider == null) {
      TfMetadataLoader.getLOG().warn("No provider schema in file '" + fileName + "'");
      return;
    }
    if (model.getLoaded().containsKey("provider." + name)) {
      TfMetadataLoader.getLOG().warn("Provider '" + name + "' is already loaded from '" + model.getLoaded().get("provider." + name) + "'");
      return;
    }
    model.getLoaded().put("provider." + name, fileName);
    ProviderType info = parseProviderInfo(context, name, provider);
    model.getProviders().add(info);
    JsonObject resources = ExtensionsKt.obj(json, "resources");
    JsonObject dataSources = ExtensionsKt.obj(json, "data-sources");
    if (resources == null && dataSources == null) {
      TfMetadataLoader.getLOG().warn("No resources nor data-sources defined for provider '" + name + "' in file '" + fileName + "'");
    }
    if (resources != null) {
      for (Map.Entry<String, JsonElement> it : resources.entrySet()) {
        model.getResources().add(parseResourceInfo(context, it, info));
      }
    }
    if (dataSources != null) {
      for (Map.Entry<String, JsonElement> it : dataSources.entrySet()) {
        model.getDataSources().add(parseDataSourceInfo(context, it, info));
      }
    }
  }

  private List<PropertyOrBlockType> parseProperties(LoadContext context, JsonObject obj, String name) {
    List<PropertyOrBlockType> result = new ArrayList<>();
    for (Map.Entry<String, JsonElement> it : obj.entrySet()) {
      result.add(base.parseSchemaElement(context, it, name));
    }
    return result;
  }

  private ProviderType parseProviderInfo(LoadContext context, String name, JsonObject obj) {
    return new ProviderType(name, parseProperties(context, obj, name));
  }

  private ResourceType parseResourceInfo(LoadContext context, Map.Entry<String, JsonElement> entry, ProviderType info) {
    String name = TfReusePoolKt.pool(entry.getKey(), context);
    assert entry.getValue() instanceof JsonObject : "Right part of resource should be object";
    JsonObject obj = (JsonObject)entry.getValue();
    PropertyOrBlockType timeouts = getTimeoutsBlock(context, obj);
    List<PropertyOrBlockType> properties = parseProperties(context, obj, name);
    if (timeouts != null) properties.add(timeouts);
    return new ResourceType(name, info, properties);
  }

  private DataSourceType parseDataSourceInfo(LoadContext context, Map.Entry<String, JsonElement> entry, ProviderType info) {
    String name = TfReusePoolKt.pool(entry.getKey(), context);
    assert entry.getValue() instanceof JsonObject : "Right part of data-source should be object";
    JsonObject obj = (JsonObject)entry.getValue();
    PropertyOrBlockType timeouts = getTimeoutsBlock(context, obj);
    List<PropertyOrBlockType> properties = parseProperties(context, obj, name);
    if (timeouts != null) properties.add(timeouts);
    return new DataSourceType(name, info, properties);
  }

  private @Nullable PropertyOrBlockType getTimeoutsBlock(LoadContext context, JsonObject obj) {
    JsonElement value = obj.remove(Constants.TIMEOUTS);
    if (value == null) return null;
    assert value instanceof JsonArray : Constants.TIMEOUTS + " should be an array";
    if (!(value instanceof JsonArray array)) return null;
    for (JsonElement element : array) {
      assert element instanceof JsonPrimitive primitive && primitive.isString()
        : Constants.TIMEOUTS + " array elements should be string, got " + (element != null ? element.getClass().getName() : null);
    }
    List<PropertyOrBlockType> timeouts = new ArrayList<>();
    for (JsonElement element : array) {
      String timeout = ExtensionsKt.stringValue(element);
      if (timeout == null) continue;
      timeouts.add(TfReusePoolKt.pool(new PropertyType(TfReusePoolKt.pool(timeout, context), Types.String), context));
      // TODO: ^ Check type, should be Time? (allowed suffixes are s, m, h)
    }
    if (timeouts.isEmpty()) return null;
    return TfReusePoolKt.pool(new BlockType("timeouts", 0,
                                            "Amount of time a specific operation is allowed to take before being considered an error", // TODO: Improve description
                                            null, true, false, false, null, null, null,
                                            TfTypeModelKt.toMap(timeouts)
    ), context);
  }
}
