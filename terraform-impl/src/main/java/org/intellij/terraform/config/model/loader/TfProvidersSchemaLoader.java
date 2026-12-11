// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.intellij.terraform.config.model.*;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;

public class TfProvidersSchemaLoader implements VersionedMetadataLoader {
  private final Set<String> supportedVersions = Set.of("0.1", "0.2", "1.0");

  @Override
  public boolean isSupportedVersion(String version) {
    return supportedVersions.contains(version);
  }

  @Override
  public boolean isSupportedType(String type) {
    return type.equals("terraform-providers-schema-json");
  }

  @Override
  public void load(LoadContext context, JsonObject json, String fileName) {
    LoadingModel model = context.getModel();
    JsonObject schemas = ExtensionsKt.obj(json, "schemas");
    JsonObject providerSchemas = ExtensionsKt.obj(schemas != null ? schemas : json, "provider_schemas");
    if (providerSchemas == null) return;
    for (Map.Entry<String, JsonElement> providerEntry : providerSchemas.entrySet()) {
      String n = providerEntry.getKey();
      ProviderType.ProviderCoordinates coordinates = ProviderType.parseCoordinates(n);
      String providerFullName = coordinates.getNamespace() + "/" + coordinates.getName();
      String providerKey = "provider." + providerFullName;
      if (model.getLoaded().containsKey(providerKey)) {
        TfMetadataLoader.getLOG().warn("Provider '" + providerFullName + "' is already loaded from '" + model.getLoaded().get(providerKey) + "'");
        continue;
      }
      JsonObject provider = (JsonObject)providerEntry.getValue();
      model.getLoaded().put(providerKey, fileName);
      JsonObject providerObj = ExtensionsKt.obj(provider, "provider");
      ProviderType providerInfo = providerObj != null
                                  ? parseProviderInfo(context, coordinates.getName(), coordinates.getNamespace(), providerObj, json)
                                  : null;
      if (providerInfo == null) {
        providerInfo = new ProviderType(coordinates.getName(), List.of(), coordinates.getNamespace());
      }
      model.getProviders().add(providerInfo);

      JsonObject resources = ExtensionsKt.obj(provider, "resource_schemas");
      JsonObject dataSources = ExtensionsKt.obj(provider, "data_source_schemas");
      if (resources == null && dataSources == null) {
        TfMetadataLoader.getLOG().warn("No resources nor data-sources defined for provider '" + providerFullName + "' in file '" + fileName + "'");
      }
      if (resources != null) {
        for (Map.Entry<String, JsonElement> it : resources.entrySet()) {
          model.getResources().add(parseResourceInfo(context, it, providerInfo));
        }
      }
      if (dataSources != null) {
        for (Map.Entry<String, JsonElement> it : dataSources.entrySet()) {
          model.getDataSources().add(parseDataSourceInfo(context, it, providerInfo));
        }
      }

      JsonObject ephemeralResource = ExtensionsKt.obj(provider, "ephemeral_resource_schemas");
      if (ephemeralResource != null) {
        for (Map.Entry<String, JsonElement> it : ephemeralResource.entrySet()) {
          EphemeralType parsed = parseEphemeralResourceInfo(context, it, providerInfo);
          if (parsed != null) model.getEphemeralResources().add(parsed);
        }
      }

      JsonObject action = ExtensionsKt.obj(provider, "action_schemas");
      if (action != null) {
        for (Map.Entry<String, JsonElement> it : action.entrySet()) {
          ActionType parsed = parseActionInfo(context, it, providerInfo);
          if (parsed != null) model.getActions().add(parsed);
        }
      }

      JsonObject function = ExtensionsKt.obj(provider, "functions");
      if (function != null) {
        for (Map.Entry<String, JsonElement> it : function.entrySet()) {
          TfFunction parsed = parseProviderFunctionInfo(context, it, providerInfo);
          if (parsed != null) model.getProviderDefinedFunctions().add(parsed);
        }
      }
    }
  }

  private @Nullable ProviderType parseProviderInfo(LoadContext context, String name, String namespace, JsonObject obj, JsonObject file) {
    BlockType parsed = TfProvidersSchemaParser.parseSchema(context, obj, name);
    if (parsed == null) return null;
    ProviderMetadata providerMetadata = TfProvidersSchemaParser.parseMetadata(ExtensionsKt.obj(file, "metadata"), name, namespace);
    return new ProviderType(providerMetadata.getName().isEmpty() ? name : providerMetadata.getName(),
                            new ArrayList<>(parsed.getProperties().values()),
                            providerMetadata.getNamespace().isEmpty() ? namespace : providerMetadata.getNamespace(),
                            providerMetadata.getTier(),
                            providerMetadata.getVersion(),
                            parsed);
  }

  private <T> @Nullable T parseBlockInfo(LoadContext context,
                                         Map.Entry<String, JsonElement> entry,
                                         BiFunction<String, BlockType, T> factory) {
    String name = TfReusePoolKt.pool(entry.getKey(), context);
    if (!(entry.getValue() instanceof JsonObject objectNode)) return null;
    BlockType block = TfProvidersSchemaParser.parseSchema(context, objectNode, name);
    if (block == null) return null;
    return factory.apply(name, block);
  }

  private ResourceType parseResourceInfo(LoadContext context, Map.Entry<String, JsonElement> entry, ProviderType info) {
    ResourceType result = parseBlockInfo(context, entry, (name, block) ->
      new ResourceType(name, info, new ArrayList<>(block.getProperties().values()), block));
    if (result == null) {
      throw new IllegalArgumentException("can't parse schema parseResourceInfo " + entry.getKey() + ", entry = " + entry);
    }
    return result;
  }

  private DataSourceType parseDataSourceInfo(LoadContext context, Map.Entry<String, JsonElement> entry, ProviderType info) {
    DataSourceType result = parseBlockInfo(context, entry, (name, block) ->
      new DataSourceType(name, info, new ArrayList<>(block.getProperties().values()), block));
    if (result == null) {
      throw new IllegalArgumentException("can't parse schema parseDataSourceInfo " + entry.getKey() + ", entry = " + entry);
    }
    return result;
  }

  private @Nullable EphemeralType parseEphemeralResourceInfo(LoadContext context, Map.Entry<String, JsonElement> entry, ProviderType info) {
    return parseBlockInfo(context, entry, (name, block) -> new EphemeralType(name, info, block));
  }

  private @Nullable ActionType parseActionInfo(LoadContext context, Map.Entry<String, JsonElement> entry, ProviderType info) {
    return parseBlockInfo(context, entry, (name, block) -> new ActionType(name, info, block));
  }

  private @Nullable TfFunction parseProviderFunctionInfo(LoadContext context, Map.Entry<String, JsonElement> entry, ProviderType info) {
    String name = TfReusePoolKt.pool(entry.getKey(), context);
    if (!(entry.getValue() instanceof JsonObject objectNode)) return null;

    String description = ExtensionsKt.string(objectNode, "description");
    String returnType = ExtensionsKt.string(objectNode, "return_type");
    List<Argument> parameters = new ArrayList<>();
    JsonArray parametersArray = ExtensionsKt.array(objectNode, "parameters");
    if (parametersArray != null) {
      for (JsonElement it : parametersArray) {
        if (!(it instanceof JsonObject parameter)) continue;
        String type = ExtensionsKt.string(parameter, "type");
        parameters.add(new Argument(new HclTypeImpl(type != null ? type : ""), ExtensionsKt.string(parameter, "name")));
      }
    }

    return new TfFunction(
      name,
      new HclTypeImpl(returnType != null ? returnType : ""),
      parameters.toArray(new Argument[0]),
      description,
      null,
      info.getType()
    );
  }
}
