// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import consulo.application.Application;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.MethodCallExpression;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class FunctionsReturnTypeHelper {
  private FunctionsReturnTypeHelper() {
  }

  private static List<@Nullable HclType> types(List<? extends BaseExpression> args) {
    List<@Nullable HclType> result = new ArrayList<>(args.size());
    for (BaseExpression arg : args) {
      result.add(ExtensionsKt.getType(arg));
    }
    return result;
  }

  private static @Nullable HclType argType(List<? extends BaseExpression> args, int index) {
    return index < args.size() ? ExtensionsKt.getType(args.get(index)) : null;
  }

  private static HclType orElse(@Nullable HclType type, HclType fallback) {
    return type != null ? type : fallback;
  }

  public static @Nullable HclType getType(MethodCallExpression<?> e) {
    Identifier methodIdentifier = e.getMethod();
    String method = methodIdentifier != null ? methodIdentifier.getName() : null;
    if (method != null && e.getCallee() == e.getMethod()) {
      // TODO: Find another way to support functions, extract to separate class?
      List<? extends BaseExpression> args = e.getParameterList().getElements();
      HclType firstArgType = argType(args, 0);
      switch (method) {
        // fix all functions with Any as return type in schema
        case "coalesce": {
          if (args.isEmpty()) return Types.Invalid;
          return orElse(HclTypeModelKt.getCommonSupertype(types(args)), Types.Any);
        }
        case "coalescelist": {
          if (args.isEmpty()) return Types.Invalid;
          return orElse(HclTypeModelKt.getCommonSupertype(types(args)), new ListType(Types.Any));
        }
        case "concat": {
          if (args.isEmpty()) return Types.Invalid;
          return orElse(HclTypeModelKt.getCommonSupertype(types(args)), new ListType(Types.Any));
        }
        case "contains":
          return Types.Boolean;
        case "csvdecode":
          return new ListType(new MapType(Types.String));
        case "element": {
          if (firstArgType == null) return Types.Any;
          if (firstArgType instanceof ListType listType) return listType.getElements();
          if (firstArgType instanceof TupleType tupleType) return HclTypeModelKt.getCommonSupertype(tupleType.getElements());
          return Types.Invalid;
        }
        case "flatten":
          return new ListType(Types.Any); // TODO: Improve
        case "index":
          return Types.Number;
        // "jsondecode" -> // could be anything
        case "keys":
          return new ListType(Types.String);
        case "lookup": {
          if (firstArgType == null) return Types.Any;
          if (firstArgType instanceof MapType mapType) return mapType.getElements();
          if (firstArgType instanceof ObjectType) return orElse(argType(args, 2), Types.Any); // TODO: Improve, try finding key in object
          return Types.Invalid;
        }
        // "merge" -> // quite complex to implement
        case "parseint":
          // no-op: falls through to the function signature lookup
          break;
        // "regex" -> // either String, List(String) or Map(String)
        case "reverse": {
          if (firstArgType == null) return Types.Any;
          if (firstArgType instanceof TupleType tupleType) {
            List<@Nullable HclType> reversed = new ArrayList<>(tupleType.getElements());
            java.util.Collections.reverse(reversed);
            return new TupleType(reversed);
          }
          if (HclTypeModelKt.isListType(firstArgType)) return firstArgType;
          return Types.Invalid;
        }
        // "setproduct" -> quite complex
        case "slice": {
          if (firstArgType == null) return Types.Any;
          if (firstArgType instanceof ListType) return firstArgType;
          if (firstArgType instanceof TupleType) return firstArgType; // TODO: Actually get elements types
          return Types.Invalid;
        }
        // "templatefile" -> truly any
        case "tobool":
          return Types.Boolean;
        case "tonumber":
          return Types.Number;
        case "tostring":
          return Types.String;
        case "tolist":
          return new ListType(Types.Any);
        case "toset":
          return new SetType(Types.Any);
        case "tomap":
          return new MapType(Types.Any);
        case "values": {
          if (firstArgType == null) return Types.Any;
          if (firstArgType instanceof MapType mapType) return new ListType(mapType.getElements());
          return Types.Invalid;
        }
        // "yamldecode" -> // could be anything
        case "zipmap": {
          HclType secondArgType = argType(args, 1);
          if (secondArgType == null) return new MapType(Types.Any);
          if (secondArgType instanceof ListType listType) return new MapType(listType.getElements());
          if (secondArgType instanceof SetType setType) return new MapType(setType.getElements());
          if (secondArgType instanceof TupleType tupleType) return new MapType(HclTypeModelKt.getCommonSupertype(tupleType.getElements()));
          return Types.Invalid;
        }

        case "totuple": {
          if (Application.get().isUnitTestMode()) {
            return new TupleType(types(args));
          }
          break;
        }
        default:
          break;
      }
      TfFunction function = TypeModelProvider.getModel(e).getFunction(method);
      return function != null ? function.getReturnType() : null;
    }
    else {
      return null;
    }
  }
}
