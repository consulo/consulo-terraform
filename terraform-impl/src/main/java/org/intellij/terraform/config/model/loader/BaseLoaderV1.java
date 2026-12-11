// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.model.*;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class BaseLoaderV1 implements BaseLoader {
  public static final BaseLoaderV1 INSTANCE = new BaseLoaderV1();

  private BaseLoaderV1() {
  }

  @Override
  public String getVersion() {
    return "1";
  }

  @Override
  public PropertyOrBlockType parseSchemaElement(LoadContext context, Map.Entry<String, JsonElement> entry, String fqnPrefix) {
    return parseSchemaElement(context, entry.getKey(), entry.getValue(), fqnPrefix);
  }

  @Override
  public PropertyOrBlockType parseSchemaElement(LoadContext context, String name, @Nullable Object value, String fqnPrefix) {
    assert value instanceof JsonObject : "Right part of schema element (field parameters) should be object";
    if (!(value instanceof JsonObject obj)) {
      throw new IllegalStateException();
    }

    if (name.equals(Constants.TIMEOUTS)) {
      throw new IllegalStateException(Constants.TIMEOUTS + " not expected here");
    }

    String fqn = fqnPrefix + "." + name;

    boolean isBlock = false;

    String rawType = ExtensionsKt.string(obj, "Type");

    // 'type' for PropertyType, 'innerTypeProperties' for BlockType
    List<PropertyOrBlockType> innerTypeProperties = null;
    HclType type = parseType(context, rawType);

    JsonObject elem = ExtensionsKt.obj(obj, "Elem");
    if (elem != null && ExtensionsKt.isNotEmpty(elem)) {
      // Valid only for TypeSet and TypeList, should parse internal structure
      // TODO: ensure set only for TypeSet and TypeList
      String et = ExtensionsKt.string(elem, "Type");
      if (et == null) et = ExtensionsKt.string(elem, "type");
      if ("SchemaElements".equals(et)) {
        String elementsType = ExtensionsKt.string(elem, "ElementsType");
        if (elementsType == null) elementsType = ExtensionsKt.string(elem, "elements-type");
        if (elementsType != null) {
          HclType parsedElementsType = parseType(context, elementsType);
          if ("List".equals(rawType)) {
            type = new ListType(parsedElementsType);
          }
          else if ("Set".equals(rawType)) {
            type = new SetType(parsedElementsType);
          }
          else if ("Map".equals(rawType)) {
            type = new MapType(parsedElementsType);
          }
          else if (elementsType.equals(rawType)) {
            // a bit weird but occurs, sometimes useful for ValidateFunc
          }
          else {
            LoadersKt.warnOrFailInInternalMode(fqn + ": Type (" + rawType + ") unexpected for SchemaElements (" + elementsType + ")");
          }
        }
      }
      else if ("SchemaInfo".equals(et)) {
        JsonObject o = ExtensionsKt.obj(elem, "Info");
        if (o == null) o = ExtensionsKt.obj(elem, "info");
        if (o != null) {
          innerTypeProperties = new ArrayList<>();
          for (Map.Entry<String, JsonElement> it : o.entrySet()) {
            innerTypeProperties.add(parseSchemaElement(context, it, fqn));
          }
          if (type.equals(Types.Array)) {
            isBlock = true;
          }
        }
      }
      else if (et == null) {
        /*
          Something like with 'Value' == 'String':
          dimensions = {
            instanceId = "i-bp1247jeep0y53nu3bnk,i-bp11gdcik8z6dl5jm84p"
            device = "/dev/vda1,/dev/vdb1"
          }
         */
        String t = ExtensionsKt.string(elem, "Type");
        if (t == null) t = ExtensionsKt.string(elem, "type");
        if (t != null) {
          HclType parsedElementsType = parseType(context, t);
          if ("List".equals(rawType)) {
            type = new ListType(parsedElementsType);
          }
          else if ("Set".equals(rawType)) {
            type = new SetType(parsedElementsType);
          }
          else if ("Map".equals(rawType)) {
            type = new MapType(parsedElementsType);
          }
          else if (t.equals(rawType)) {
            // a bit weird but occurs, sometimes useful for ValidateFunc
          }
          else {
            LoadersKt.warnOrFailInInternalMode(fqn + ": Type (" + rawType + ") unexpected when present Elem.Type (" + t + ")");
          }
        }
      }
      else {
        LoadersKt.warnOrFailInInternalMode(fqn + ": unexpected Elem.Type: " + et);
      }
    }

    List<String> conflicts = LoaderUtil.parseConflicts(context, ExtensionsKt.array(obj, "ConflictsWith"));

    String deprecated = ExtensionsKt.string(obj, "Deprecated");
    JsonObject defaultObj = ExtensionsKt.obj(obj, "Default");
    boolean has_default = defaultObj != null && ExtensionsKt.isNotEmpty(defaultObj);
    String defaultFunc = ExtensionsKt.string(obj, "DefaultFunc");
    boolean has_default_function = defaultFunc != null && !defaultFunc.isEmpty();
    // || m["InputDefault"]?.string("value") != null // Not sure about this property TODO: Investigate how it works in terraform

    LoadingModel.Additional additional = context.getModel().getExternal().get(fqn);
    if (additional == null) additional = new LoadingModel.Additional(name);
    // TODO: Consider move 'has_default' to Additional

    boolean required = LoaderUtil.firstNonNull(additional.getRequired(), ExtensionsKt.bool(obj, "Required"));
    boolean optional = LoaderUtil.firstNonNull(additional.getOptional(), ExtensionsKt.bool(obj, "Optional"));
    boolean computed = LoaderUtil.firstNonNull(ExtensionsKt.bool(obj, "Computed"), null);

    if (type.equals(Types.Object)) {
      isBlock = true;
    }

    String description = additional.getDescription() != null ? additional.getDescription() : ExtensionsKt.string(obj, "Description");

    // External description and hint overrides one from model
    if (isBlock) {
      // TODO: Do something with a additional.hint
      Map<String, PropertyOrBlockType> properties = innerTypeProperties != null ? TfTypeModelKt.toMap(innerTypeProperties) : Map.of();
      return TfReusePoolKt.pool(new BlockType(TfReusePoolKt.pool(name, context),
                                              0,
                                              LoaderUtil.pool(description, context),
                                              null,
                                              optional,
                                              required,
                                              computed,
                                              LoaderUtil.pool(deprecated, context),
                                              conflicts,
                                              null,
                                              properties), context);
    }
    return TfReusePoolKt.pool(new PropertyType(TfReusePoolKt.pool(name, context), type, additional.getHint(),
                                               true,
                                               LoaderUtil.pool(description, context),
                                               null,
                                               optional,
                                               required,
                                               computed,
                                               false,
                                               LoaderUtil.pool(deprecated, context),
                                               conflicts,
                                               has_default || has_default_function), context);
  }

  @Override
  public HclType parseType(LoadContext context, @Nullable String string) {
    /*
    From  terraform/helper/schema/valuetype.go
    const (
            TypeInvalid ValueType = iota
            TypeBool
            TypeInt
            TypeFloat
            TypeString
            TypeList
            TypeMap
            TypeSet
            typeObject
    )
    */
    if (string == null) return Types.Invalid;
    String key = string.startsWith("Type") ? string.substring("Type".length()) : string;
    return switch (key) {
      case "Bool" -> Types.Boolean;
      case "Int" -> Types.Number;
      case "Float" -> Types.Number;
      case "String" -> Types.String;
      case "List" -> Types.Array;
      case "Set" -> Types.Array;
      case "Map" -> Types.Object;
      case "Any" -> Types.Any;
      default -> Types.Invalid;
    };
  }
}
