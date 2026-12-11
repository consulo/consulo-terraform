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

/**
 * Loads the builtin functions from the output of `terraform metadata functions -json`.
 * <p>
 * The output also lists each function under the `core::` namespace. The loader skips these names.
 */
public class TfFunctionSignaturesLoader implements VersionedMetadataLoader {
  @Override
  public boolean isSupportedVersion(String version) {
    return version.equals("1.0");
  }

  @Override
  public boolean isSupportedType(String type) {
    return type.equals(TfFunctionSignaturesLoaderKt.FUNCTION_SIGNATURES_TYPE);
  }

  @Override
  public void load(LoadContext context, JsonObject json, String fileName) {
    LoadingModel model = context.getModel();
    JsonObject signatures = ExtensionsKt.obj(json, "function_signatures");
    if (signatures == null) return;
    if (model.getLoaded().containsKey("functions")) {
      TfMetadataLoader.getLOG().warn("Functions definitions already loaded from '" + model.getLoaded().get("functions") + "'");
      return;
    }
    model.getLoaded().put("functions", fileName);
    for (Map.Entry<String, JsonElement> entry : signatures.entrySet()) {
      String name = entry.getKey();
      if (name.contains("::") || !(entry.getValue() instanceof JsonObject signature)) continue;
      model.getFunctions().add(parseFunction(context, name, signature));
    }
  }

  private TfFunction parseFunction(LoadContext context, String name, JsonObject signature) {
    List<Argument> arguments = new ArrayList<>();
    JsonArray parameters = ExtensionsKt.array(signature, "parameters");
    if (parameters != null) {
      for (JsonElement it : parameters) {
        if (!(it instanceof JsonObject parameter)) continue;
        arguments.add(new Argument(parseType(context, parameter.get("type")), ExtensionsKt.string(parameter, "name")));
      }
    }
    JsonObject variadicParameter = ExtensionsKt.obj(signature, "variadic_parameter");
    VariadicArgument variadic = variadicParameter != null
                                ? new VariadicArgument(parseType(context, variadicParameter.get("type")),
                                                       ExtensionsKt.string(variadicParameter, "name"))
                                : null;
    String description = ExtensionsKt.string(signature, "description");
    return new TfFunction(
      TfReusePoolKt.pool(name, context),
      parseType(context, signature.get("return_type")),
      arguments.toArray(new Argument[0]),
      description != null ? TfReusePoolKt.pool(description, context) : null,
      variadic,
      null
    );
  }

  private HclType parseType(LoadContext context, @Nullable JsonElement node) {
    return node != null ? TfProvidersSchemaParser.parseType(context, node) : Types.Invalid;
  }
}
