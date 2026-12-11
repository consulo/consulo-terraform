// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.document.util.TextRange;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.psi.PsiElement;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.HclTypeModelKt;
import org.intellij.terraform.config.model.ListType;
import org.intellij.terraform.config.model.MapType;
import org.intellij.terraform.config.model.OptionalType;
import org.intellij.terraform.config.model.SetType;
import org.intellij.terraform.config.model.TupleType;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLMethodCallExpression;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Beware: validator have recursive nature, must be called only on HCLExpression which is root of type specification
public class TypeSpecificationValidator {
  private final @Nullable ProblemsHolder holder;
  private final boolean constraint;
  private final boolean supportArglessTypes;

  public TypeSpecificationValidator(@Nullable ProblemsHolder holder, boolean constraint) {
    this(holder, constraint, false);
  }

  public TypeSpecificationValidator(@Nullable ProblemsHolder holder, boolean constraint, boolean supportArglessTypes) {
    this.holder = holder;
    this.constraint = constraint;
    this.supportArglessTypes = supportArglessTypes;
  }

  protected @Nullable HclType error(PsiElement element, LocalizeValue description) {
    return error(element, description, null);
  }

  @RequiredReadAction
  protected @Nullable HclType error(PsiElement element, LocalizeValue description, @Nullable TextRange range) {
    if (holder != null) {
      holder.newProblem(description).range(element, range).create();
    }
    return null;
  }

  @RequiredReadAction
  public @Nullable HclType getType(HCLExpression e) {
    if (e instanceof HCLIdentifier identifier) return checkIdentifier(identifier);
    if (e instanceof HCLMethodCallExpression call) return checkMethodCallExpression(call);
    return error(e, HCLLocalize.typeSpecificationValidatorIllegalTypeSpecificationErrorMessage());
  }

  @RequiredReadAction
  private @Nullable HclType checkIdentifier(HCLIdentifier o) {
    String kw = o.getId();
    switch (kw) {
      case "bool":
        return Types.Boolean;
      case "string":
        return Types.String;
      case "number":
        return Types.Number;
      case "any":
        if (constraint) return Types.Any;
        return error(o, HCLLocalize.typeSpecificationValidatorExactTypeRequiredErrorMessage(kw));
      case "list":
      case "set":
      case "map":
        if (!supportArglessTypes) {
          return error(o, HCLLocalize.typeSpecificationValidatorCollectionArgumentRequiredErrorMessage(kw));
        }
        switch (kw) {
          case "list":
            return new ListType(null);
          case "set":
            return new SetType(null);
          case "map":
            return new MapType(null);
          default:
            return Types.Any;
        }
      case "object":
        if (!supportArglessTypes) {
          return error(o, HCLLocalize.typeSpecificationValidatorObjectArgumentRequiredErrorMessage());
        }
        return HclTypeModelKt.ObjectType(null);
      case "tuple":
        if (!supportArglessTypes) {
          return error(o, HCLLocalize.typeSpecificationValidatorTupleArgumentRequiredErrorMessage());
        }
        return new TupleType(Collections.emptyList());
      default:
        return error(o, HCLLocalize.typeSpecificationValidatorInvalidTypeSpecificationErrorMessage(kw));
    }
  }

  @RequiredReadAction
  private @Nullable HclType checkMethodCallExpression(HCLMethodCallExpression e) {
    // In case of error fail-fast, do not descend
    HCLIdentifier method = e.getCallee();
    String methodName = method.getId();
    switch (methodName) {
      case "bool", "string", "number", "any" -> {
        return error(e.getCallee(), HCLLocalize.typeSpecificationValidatorNoArgumentExpectedErrorMessage(methodName));
      }
      case "list", "set", "map", "optional", "object", "tuple" -> {
      }
      default -> error(e.getCallee(), HCLLocalize.typeSpecificationValidatorInvalidTypeSpecificationErrorMessage(e.getCallee().getText()));
    }

    List<HCLExpression> params = e.getParameterList().getElements();
    int paramsSize = params.size();
    if (paramsSize != 1) {
      TextRange range = paramsSize > 1
                        ? new TextRange(params.get(1).getStartOffsetInParent(),
                                        params.get(paramsSize - 1).getStartOffsetInParent() + params.get(paramsSize - 1).getTextLength())
                        : null;
      switch (methodName) {
        case "list", "set", "map" -> {
          return error(e.getParameterList(),
                       HCLLocalize.typeSpecificationValidatorCollectionArgumentRequiredErrorMessage(methodName), range);
        }
        case "object" -> {
          return error(e.getParameterList(), HCLLocalize.typeSpecificationValidatorObjectArgumentRequiredErrorMessage(), range);
        }
        case "tuple" -> {
          return error(e.getParameterList(), HCLLocalize.typeSpecificationValidatorTupleArgumentRequiredErrorMessage(), range);
        }
        default -> {
        }
      }
    }
    if (methodName.equals("optional") && !(paramsSize == 1 || paramsSize == 2)) {
      return error(e.getParameterList(), HCLLocalize.typeSpecificationValidatorOptionalArgumentRequiredErrorMessage());
    }

    if (params.isEmpty()) {
      // the Kotlin original throws NoSuchElementException on `params.first()` here
      return null;
    }
    HCLExpression firstArgument = params.get(0);
    switch (methodName) {
      case "bool", "string", "number", "any" -> {
        return error(e.getCallee(), HCLLocalize.typeSpecificationValidatorNoArgumentExpectedErrorMessage(methodName));
      }
      case "list" -> {
        return new ListType(getType(firstArgument));
      }
      case "set" -> {
        return new SetType(getType(firstArgument));
      }
      case "map" -> {
        return new MapType(getType(firstArgument));
      }
      case "optional" -> {
        return new OptionalType(getType(firstArgument));
      }
      case "object" -> {
        if (!(firstArgument instanceof HCLObject obj)) {
          return error(firstArgument, HCLLocalize.typeSpecificationValidatorObjectArgumentMapRequiredErrorMessage());
        }
        for (HCLBlock it : obj.getBlockList()) {
          error(it, HCLLocalize.typeSpecificationValidatorBlockNotAllowedErrorMessage());
        }
        Map<String, @Nullable HclType> map = new LinkedHashMap<>();
        for (HCLProperty it : obj.getPropertyList()) {
          if (!(it.getNameElement() instanceof HCLIdentifier)) {
            error(it.getNameElement(),
                  HCLLocalize.typeSpecificationValidatorObjectConstructorMapKeysMustBeAttributeNamesErrorMessage());
          }
          HCLExpression expr = it.getValue();
          map.put(it.getName(), expr != null ? getType(expr) : null);
        }
        return HclTypeModelKt.ObjectType(map);
      }
      case "tuple" -> {
        if (!(firstArgument instanceof HCLArray array)) {
          return error(firstArgument, HCLLocalize.typeSpecificationValidatorTupleArgumentRequiredErrorMessage());
        }
        List<@Nullable HclType> types = new ArrayList<>();
        for (HCLExpression it : array.getElements()) {
          types.add(getType(it));
        }
        return new TupleType(types);
      }
      default -> error(e.getCallee(), HCLLocalize.typeSpecificationValidatorInvalidTypeConstructorErrorMessage(methodName));
    }
    return null;
  }
}
