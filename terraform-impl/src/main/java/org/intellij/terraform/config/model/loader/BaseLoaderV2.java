// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import consulo.language.ast.ASTNode;
import consulo.language.lexer.Lexer;
import consulo.language.parser.ParserDefinition;
import consulo.language.parser.PsiBuilder;
import consulo.language.parser.PsiBuilderFactory;
import consulo.language.version.LanguageVersion;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.TerraformLanguage;
import org.intellij.terraform.config.TfParserDefinition;
import org.intellij.terraform.config.inspection.TypeSpecificationValidator;
import org.intellij.terraform.config.model.*;
import org.intellij.terraform.hcl.HCLParser;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class BaseLoaderV2 implements BaseLoader {
  public static final BaseLoaderV2 INSTANCE = new BaseLoaderV2();

  private BaseLoaderV2() {
  }

  @Override
  public String getVersion() {
    return "2";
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

    String configExplicitMode = ExtensionsKt.string(obj, "ConfigExplicitMode");
    String configImplicitMode = ExtensionsKt.string(obj, "ConfigImplicitMode");
    boolean isBlock;
    if ("Attr".equals(configExplicitMode)) {
      isBlock = false;
    }
    else if ("Block".equals(configExplicitMode)) {
      isBlock = true;
    }
    else if ("Attr".equals(configImplicitMode)) {
      isBlock = false;
    }
    else if ("Block".equals(configImplicitMode)) {
      isBlock = true;
    }
    /*
      From terraform code:
      > Computed-only schemas are always handled as attributes,
      > because they never appear in configuration.
      Yet for us it's ok to use them as blocks, see terraform-metadata for code
     */
    else if ("ComputedBlock".equals(configImplicitMode)) {
      isBlock = true;
    }
    else {
      isBlock = LoaderUtil.firstNonNull(ExtensionsKt.bool(obj, "IsBlock"), null);
    }

    String rawType = ExtensionsKt.string(obj, "Type");

    // 'type' for PropertyType, 'innerTypeProperties' for BlockType
    List<PropertyOrBlockType> innerTypeProperties = null;
    HclType type = parseType(context, rawType);

    JsonObject elem = ExtensionsKt.obj(obj, "Elem");
    if (elem != null) {
      String et = ExtensionsKt.string(elem, "Type");
      if ("SchemaElements".equals(et)) {
        if (isBlock) {
          LoadersKt.warnOrFailInInternalMode(fqn + ": is block but Elem.Type is SchemaElements");
        }
        String elementsType = ExtensionsKt.string(elem, "ElementsType");
        if (elementsType == null) {
          LoadersKt.warnOrFailInInternalMode(fqn + ": Elem.ElementsType is null");
        }
        else {
          HclType parsedElementsType = parseSimpleType(elementsType);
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
        if (!isBlock) {
          if ("Attr".equals(configExplicitMode)) {
            // Special case for blocks which could be also set as attr with empty list/set
            // TODO: Reconsider keeping it as PropertyType
            isBlock = true;
          }
          else {
            LoadersKt.warnOrFailInInternalMode(fqn + ": is not block yet have Elem.Type == SchemaInfo");
          }
        }

        // null due to omitempty, means no arguments in block
        innerTypeProperties = new ArrayList<>();
        if (o != null) {
          for (Map.Entry<String, JsonElement> it : o.entrySet()) {
            innerTypeProperties.add(parseSchemaElement(context, it, fqn));
          }
        }

        // TODO: Set type as List/Set/Map type with innerTypeProperties
        //  Convert innerTypeProperties to parts of ObjectType
      }
      else if (et == null) {
        // Subclass of schema.ValueType originally used, e.g. TypeString
        /*
          "kms_encryption_context": {
            Type:     schema.TypeMap,
            Optional: true,
            Elem: schema.TypeString,
          },
        */
        String t = ExtensionsKt.string(elem, "Value");
        if (isBlock) {
          LoadersKt.warnOrFailInInternalMode(fqn + ": is block but Elem.Value is '" + t + "'");
        }
        if (Objects.equals(t, rawType)) {
          // just ignore, looks like bug in terraform plugin source code
        }
        else if (t != null) {
          HclType parsedInnerType = parseSimpleType(t);
          if ("List".equals(rawType)) {
            type = new ListType(parsedInnerType);
          }
          else if ("Set".equals(rawType)) {
            type = new SetType(parsedInnerType);
          }
          else if ("Map".equals(rawType)) {
            type = new MapType(parsedInnerType);
          }
          else {
            LoadersKt.warnOrFailInInternalMode(fqn + ": unexpected " + t + ", " + rawType);
          }
        }
        else {
          LoadersKt.warnOrFailInInternalMode(fqn + ": Elem.Value is null");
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


    LoadingModel.Additional additional = context.getModel().getExternal().get(fqn);
    if (additional == null) additional = new LoadingModel.Additional(name);

    boolean required = LoaderUtil.firstNonNull(additional.getRequired(), ExtensionsKt.bool(obj, "Required"));
    boolean optional = LoaderUtil.firstNonNull(additional.getOptional(), ExtensionsKt.bool(obj, "Optional"));
    boolean computed = LoaderUtil.firstNonNull(ExtensionsKt.bool(obj, "Computed"), null);

    String description = additional.getDescription() != null ? additional.getDescription() : ExtensionsKt.string(obj, "Description");

    // External description and hint overrides one from model
    if (isBlock) {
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
    if (string == null) return Types.Invalid;
    int paren = string.indexOf('(');
    if (paren == -1) {
      return parseSimpleType(string);
    }
    assert string.endsWith(")");
    String input = string.toLowerCase(Locale.getDefault());
    HCLExpression expression = generateValuePsi(input);
    assert expression != null : "Failed to parse type (generate psi): " + input;
    HclType type = expression != null ? new TypeSpecificationValidator(null, true).getType(expression) : null;
    assert type != null : "Failed to parse type: " + input;
    return type != null ? type : Types.Object;
  }

  private HclType parseSimpleType(@Nullable String string) {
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
    String key = string.startsWith("cty.") ? string.substring("cty.".length()) : string;
    switch (key) {
      case "Bool":
        return Types.Boolean;
      case "Int":
        return Types.Number;
      case "Float":
        return Types.Number;
      case "String":
        return Types.String;
      case "List":
        return Types.Array;
      case "Set":
        return Types.Array;
      case "Map":
        return Types.Object;
      case "Any":
        return Types.Any;

      // HCL2
      // schema.NestingMode for Blocks:
      // * NestingSingle
      // * NestingGroup
      // * NestingList
      // * NestingSet
      // * NestingMap
      case "NestingSingle":
        return Types.Any;
      case "NestingGroup":
        return Types.Any;
      case "NestingList":
        return Types.Array;
      case "NestingSet":
        return Types.Array;
      case "NestingMap":
        return Types.Object;

      // HCL2
      // cty types
      case "Number":
        return Types.Number;
      case "Expression":
        return Types.Expression;

      default: {
        String message = "Unsupported type '" + string + "'";
        LoadersKt.warnOrFailInInternalMode(message);
        return Types.Invalid;
      }
    }
  }

  private @Nullable HCLExpression generateValuePsi(String input) {
    String text = "foo = " + input;

    ParserDefinition parserDefinition = Objects.requireNonNull(ParserDefinition.forLanguage(TerraformLanguage.INSTANCE));
    LanguageVersion languageVersion = TerraformLanguage.INSTANCE.getVersions()[0];
    Lexer lexer = TfParserDefinition.createLexer();
    PsiBuilder builder = PsiBuilderFactory.getInstance().createBuilder(parserDefinition, lexer, languageVersion, text);
    HCLParser parser = new HCLParser();

    ASTNode root = parser.parse(parserDefinition.getFileNodeType(), builder, languageVersion);
    HCLProperty property = (HCLProperty)Objects.requireNonNull(Objects.requireNonNull(root.getPsi()).getFirstChild());
    return property.getValue();
  }
}
