// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.model.*;
import org.jspecify.annotations.Nullable;

import java.util.*;

public final class TfProvidersSchemaParser {
  private TfProvidersSchemaParser() {
  }

  /*
    type schema struct {
      Version uint64 `json:"version"`
      Block   *block `json:"block,omitempty"`
    }
   */
  public static @Nullable BlockType parseSchema(LoadContext context, JsonObject obj, String name) {
    JsonObject block = ExtensionsKt.obj(obj, "block");
    if (block == null) return null;
    return parseBlock(context, block, name, null);
  }

  public static ProviderMetadata parseMetadata(@Nullable JsonObject obj, String name, String namespace) {
    JsonObject provider = obj != null ? ExtensionsKt.obj(obj, (namespace + "/" + name).toLowerCase(Locale.ROOT)) : null;
    JsonObject attrs = provider != null ? ExtensionsKt.obj(provider, "attributes") : null;
    if (attrs == null) return new ProviderMetadata();
    String tierLabel = ExtensionsKt.string(attrs, "tier");
    ProviderTier tier = tierLabel != null ? ProviderTier.findByLabel(tierLabel) : null;
    return new ProviderMetadata(
      orEmpty(ExtensionsKt.string(attrs, "name")),
      orEmpty(ExtensionsKt.string(attrs, "namespace")),
      orEmpty(ExtensionsKt.string(attrs, "full-name")),
      orEmpty(ExtensionsKt.string(attrs, "source")),
      orEmpty(ExtensionsKt.string(attrs, "version")),
      tier != null ? tier : ProviderTier.TIER_NONE
    );
  }

  private static String orEmpty(@Nullable String s) {
    return s != null ? s : "";
  }

  private static boolean orFalse(@Nullable Boolean b) {
    return b != null && b;
  }

  private static @Nullable String pool(@Nullable String s, LoadContext context) {
    return s != null ? TfReusePoolKt.pool(s, context) : null;
  }

  /*
type attribute struct {
AttributeType       json.RawMessage `json:"type,omitempty"`
AttributeNestedType *nestedType     `json:"nested_type,omitempty"`
Description         string          `json:"description,omitempty"`
DescriptionKind     string          `json:"description_kind,omitempty"`
Deprecated          bool            `json:"deprecated,omitempty"`
Required            bool            `json:"required,omitempty"`
Optional            bool            `json:"optional,omitempty"`
Computed            bool            `json:"computed,omitempty"`
Sensitive           bool            `json:"sensitive,omitempty"`
}
 */
  private static PropertyOrBlockType parseAttribute(LoadContext context, String name, @Nullable Object value, String fqnPrefix) {
    if (!(value instanceof JsonObject obj)) {
      throw new IllegalStateException("Right part of schema element (field parameters) should be object");
    }
    if (name.equals(Constants.TIMEOUTS)) {
      throw new IllegalStateException(Constants.TIMEOUTS + " not expected here");
    }

    String fqn = fqnPrefix + "." + name;

    HclType type;
    JsonElement rawType = obj.get("type");
    if (rawType != null) {
      type = parseType(context, rawType);
    }
    else {
      JsonObject nested_type = ExtensionsKt.obj(obj, "nested_type");
      type = parseAttrNestedType(context, Objects.requireNonNull(nested_type), fqn);
    }

    String description = ExtensionsKt.string(obj, "description");
    String descriptionKind = ExtensionsKt.string(obj, "description_kind");
    if (descriptionKind == null) descriptionKind = "plain";

    boolean deprecated = orFalse(ExtensionsKt.bool(obj, "deprecated"));
    boolean required = orFalse(ExtensionsKt.bool(obj, "required"));
    boolean optional = orFalse(ExtensionsKt.bool(obj, "optional"));
    boolean computed = orFalse(ExtensionsKt.bool(obj, "computed"));
    boolean sensitive = orFalse(ExtensionsKt.bool(obj, "sensitive"));

    LoadingModel.Additional additional = context.getModel().getExternal().get(fqn);

    if (isAttributeAsBlock(type)) {
      Map<String, PropertyOrBlockType> properties = new LinkedHashMap<>();
      if (type instanceof ContainerType<?> containerType && containerType.getElements() instanceof ObjectType objectType) {
        Map<String, @Nullable HclType> elements = objectType.getElements();
        if (elements != null) {
          for (Map.Entry<String, @Nullable HclType> entry : elements.entrySet()) {
            HclType v = entry.getValue();
            properties.put(entry.getKey(), new PropertyType(entry.getKey(), v != null ? v : Types.Any));
          }
        }
      }
      return new BlockType(
        TfReusePoolKt.pool(name, context),
        0,
        pool(description, context),
        TfReusePoolKt.pool(descriptionKind, context),
        optional,
        required,
        computed,
        deprecated ? "DEPRECATED" : null,
        null,
        null,
        properties
      );
    }

    // External description and hint overrides one from model
    return TfReusePoolKt.pool(new PropertyType(
      TfReusePoolKt.pool(name, context), type, additional != null ? additional.getHint() : null,
      true,
      pool(description, context),
      TfReusePoolKt.pool(descriptionKind, context),
      optional,
      required,
      computed,
      sensitive,
      deprecated ? "DEPRECATED" : null,
      null,
      false
    ), context);
  }

  // https://developer.hashicorp.com/terraform/language/attr-as-blocks
  private static boolean isAttributeAsBlock(HclType type) {
    if (!(type instanceof ContainerType<?> containerType)) return false;
    if (!(type instanceof SetType) && !(type instanceof ListType)) return false;
    return containerType.getElements() instanceof ObjectType || containerType.getElements() == null;
  }

  /*
    type blockType struct {
      NestingMode string `json:"nesting_mode,omitempty"`
      Block       *block `json:"block,omitempty"`
      MinItems    uint64 `json:"min_items,omitempty"`
      MaxItems    uint64 `json:"max_items,omitempty"`
    }
 */
  private static PropertyOrBlockType parseBlockType(LoadContext context, String name, @Nullable Object value) {
    if (!(value instanceof JsonObject obj)) {
      throw new IllegalStateException("Right part of schema element (field parameters) should be object");
    }

    if (name.equals(Constants.TIMEOUTS)) {
      throw new IllegalStateException(Constants.TIMEOUTS + " not expected here");
    }

    JsonObject block = Objects.requireNonNull(ExtensionsKt.obj(obj, "block"));
    String nestingMode = ExtensionsKt.string(obj, "nesting_mode");
    Number minItems = ExtensionsKt.number(obj, "min_items");
    Number maxItems = ExtensionsKt.number(obj, "max_items");

    return parseBlock(
      context,
      block,
      name,
      new NestingInfo(Objects.requireNonNull(NestingType.fromString(Objects.requireNonNull(nestingMode))),
                      minItems != null ? minItems.intValue() : null,
                      maxItems != null ? maxItems.intValue() : null)
    );
  }

  /*
   type block struct {
     Attributes      map[string]*attribute `json:"attributes,omitempty"`
     BlockTypes      map[string]*blockType `json:"block_types,omitempty"`
     Description     string                `json:"description,omitempty"`
     DescriptionKind string                `json:"description_kind,omitempty"`
     Deprecated      bool                  `json:"deprecated,omitempty"`
   }
  */
  private static BlockType parseBlock(LoadContext context, JsonObject block, String name, @Nullable NestingInfo nesting) {
    JsonObject attributes = ExtensionsKt.obj(block, "attributes");
    JsonObject blockTypes = ExtensionsKt.obj(block, "block_types");

    String description = ExtensionsKt.string(block, "description");
    String descriptionKind = ExtensionsKt.string(block, "description_kind");
    if (descriptionKind == null) descriptionKind = "plain";

    boolean deprecated = orFalse(ExtensionsKt.bool(block, "deprecated"));

    Map<String, PropertyOrBlockType> properties = new LinkedHashMap<>();
    if (attributes != null) {
      for (Map.Entry<String, JsonElement> entry : attributes.entrySet()) {
        PropertyOrBlockType it = parseAttribute(context, entry.getKey(), entry.getValue(), name);
        properties.put(it.getName(), it);
      }
    }
    if (blockTypes != null) {
      for (Map.Entry<String, JsonElement> entry : blockTypes.entrySet()) {
        PropertyOrBlockType it = parseBlockType(context, entry.getKey(), entry.getValue());
        properties.put(it.getName(), it);
      }
    }

    return TfReusePoolKt.pool(new BlockType(
      TfReusePoolKt.pool(name, context),
      0,
      pool(description, context),
      TfReusePoolKt.pool(descriptionKind, context),
      true,
      false,
      false,
      deprecated ? "DEPRECATED" : null,
      null,
      nesting,
      properties
    ), context);
  }

  public static HclType parseType(LoadContext context, JsonElement node) {
    String string = ExtensionsKt.stringValue(node);
    if (string != null) {
      HclType type = switch (string.toLowerCase(Locale.getDefault())) {
        case "bool" -> Types.Boolean;
        case "number" -> Types.Number;
        case "string" -> Types.String;
        case "dynamic" -> Types.Any;
        default -> {
          LoadersKt.warnOrFailInInternalMode("Unsupported type '" + node + "'");
          yield Types.Invalid;
        }
      };
      return TfReusePoolKt.pool(type, context);
    }

    // Based on cty.Type#MarshalJSON
    if (node instanceof JsonArray array) {
      assert array.get(0) instanceof JsonPrimitive primitive && primitive.isString();
      String kind = ExtensionsKt.stringValue(array.get(0));
      if (kind != null) {
        switch (kind) {
          case "list" -> {
            assert array.size() == 2;
            return TfReusePoolKt.pool(new ListType(parseType(context, array.get(1))), context);
          }
          case "set" -> {
            assert array.size() == 2;
            return TfReusePoolKt.pool(new SetType(parseType(context, array.get(1))), context);
          }
          case "map" -> {
            assert array.size() == 2;
            return TfReusePoolKt.pool(new MapType(parseType(context, array.get(1))), context);
          }
          case "object" -> {
            assert array.get(1).isJsonObject();
            assert array.size() == 2 || (array.size() == 3 && array.get(2).isJsonArray());

            JsonObject obj = (JsonObject)array.get(1);
            Map<String, @Nullable HclType> attributes = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
              attributes.put(entry.getKey(), parseType(context, entry.getValue()));
            }

            // optional is a list of names (strings)
            Set<String> optional = null;
            if (array.size() == 3) {
              optional = new LinkedHashSet<>();
              for (JsonElement element : (JsonArray)array.get(2)) {
                String value = ExtensionsKt.stringValue(element);
                if (value != null) optional.add(value);
              }
            }

            return HclTypeModelKt.ObjectType(attributes, optional);
          }
          case "tuple" -> {
            assert array.get(1).isJsonArray();
            assert array.size() == 2;
            List<@Nullable HclType> elements = new ArrayList<>();
            for (JsonElement element : (JsonArray)array.get(1)) {
              elements.add(parseType(context, element));
            }
            return TfReusePoolKt.pool(new TupleType(elements), context);
          }
          default -> {
          }
        }
      }
    }

    LoadersKt.warnOrFailInInternalMode("Unsupported type '" + node + "'");
    return Types.Invalid;
  }

  /*
type nestedType struct {
Attributes  map[string]*attribute `json:"attributes,omitempty"`
NestingMode string                `json:"nesting_mode,omitempty"`
MinItems    uint64                `json:"min_items,omitempty"`
MaxItems    uint64                `json:"max_items,omitempty"`
}
   */
  private static HclType parseAttrNestedType(LoadContext context, JsonObject node, String fqnPrefix) {
    JsonObject attributes = ExtensionsKt.obj(node, "attributes");

    String nestingMode = ExtensionsKt.string(node, "nesting_mode");
    Number minItems = ExtensionsKt.number(node, "min_items");
    Number maxItems = ExtensionsKt.number(node, "max_items");

    new NestingInfo(Objects.requireNonNull(NestingType.fromString(Objects.requireNonNull(nestingMode))),
                    minItems != null ? minItems.intValue() : null,
                    maxItems != null ? maxItems.intValue() : null);

    Map<String, @Nullable HclType> nestedElements = new LinkedHashMap<>();
    if (attributes != null) {
      for (Map.Entry<String, JsonElement> entry : attributes.entrySet()) {
        PropertyOrBlockType it = parseAttribute(context, entry.getKey(), entry.getValue(), fqnPrefix);
        nestedElements.put(it.getName(), asType(it));
      }
    }

    HclType nested = TfReusePoolKt.pool(HclTypeModelKt.ObjectType(nestedElements), context);

    switch (nestingMode) {
      case "single":
        return Types.Any; // TODO: check
      //"group" -> return Types.Any // TODO: check
      case "list":
        return TfReusePoolKt.pool(new ListType(nested), context);
      case "set":
        return TfReusePoolKt.pool(new SetType(nested), context);
      case "map":
        return TfReusePoolKt.pool(new MapType(nested), context);
      default:
        break;
    }

    LoadersKt.warnOrFailInInternalMode("Unsupported nested type: " + node);
    return Types.Invalid;
  }

  private static @Nullable HclType asType(PropertyOrBlockType receiver) {
    if (receiver instanceof PropertyType propertyType) return propertyType.getType();
    if (receiver instanceof BlockType blockType) return blockType;
    return null;
  }
}
