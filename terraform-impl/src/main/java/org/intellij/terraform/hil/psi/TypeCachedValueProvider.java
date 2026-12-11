// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.application.util.CachedValueProvider;
import consulo.language.ast.IElementType;
import consulo.language.ast.TokenSet;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.util.LanguageCachedValueUtil;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.logging.Logger;
import consulo.util.lang.Pair;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.DataSourceType;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.FunctionsReturnTypeHelper;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.HclTypeModelKt;
import org.intellij.terraform.config.model.ListType;
import org.intellij.terraform.config.model.MapType;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.ModuleType;
import org.intellij.terraform.config.model.ObjectType;
import org.intellij.terraform.config.model.PrimitiveType;
import org.intellij.terraform.config.model.ResourceType;
import org.intellij.terraform.config.model.SetType;
import org.intellij.terraform.config.model.TfFunction;
import org.intellij.terraform.config.model.TupleType;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLBooleanLiteral;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLForArrayExpression;
import org.intellij.terraform.hcl.psi.HCLForExpression;
import org.intellij.terraform.hcl.psi.HCLForIntro;
import org.intellij.terraform.hcl.psi.HCLForObjectExpression;
import org.intellij.terraform.hcl.psi.HCLHeredocLiteral;
import org.intellij.terraform.hcl.psi.HCLNullLiteral;
import org.intellij.terraform.hcl.psi.HCLNumberLiteral;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hcl.psi.common.BinaryExpression;
import org.intellij.terraform.hcl.psi.common.CollectionExpression;
import org.intellij.terraform.hcl.psi.common.ConditionalExpression;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.IndexSelectExpression;
import org.intellij.terraform.hcl.psi.common.LiteralExpression;
import org.intellij.terraform.hcl.psi.common.MethodCallExpression;
import org.intellij.terraform.hcl.psi.common.ParameterList;
import org.intellij.terraform.hcl.psi.common.ParenthesizedExpression;
import org.intellij.terraform.hcl.psi.common.ProviderDefinedFunction;
import org.intellij.terraform.hcl.psi.common.SelectExpression;
import org.intellij.terraform.hcl.psi.common.UnaryExpression;
import org.intellij.terraform.hil.HILElementTypes;
import org.intellij.terraform.hil.patterns.HILPatterns;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

public class TypeCachedValueProvider implements CachedValueProvider<HclType> {
  private static final Logger LOG = Logger.getInstance(TypeCachedValueProvider.class);

  private final BaseExpression e;

  private TypeCachedValueProvider(BaseExpression e) {
    this.e = e;
  }

  public static @Nullable HclType getType(BaseExpression e) {
    return LanguageCachedValueUtil.getCachedValue(e, new TypeCachedValueProvider(e));
  }

  private static @Nullable HclType doGetType(ParenthesizedExpression<?> e) {
    BaseExpression expression = e.getExpression();
    if (expression == null) return Types.Any;
    return ExtensionsKt.getType(expression);
  }

  private static @Nullable HclType doGetType(LiteralExpression e) {
    if (e instanceof ILLiteralExpression literal) {
      if (literal.getDoubleQuotedString() != null) return Types.String;
      if (literal.getNumber() != null) return Types.Number;
      if ("true".equalsIgnoreCase(literal.getText())) return Types.Boolean;
      if ("false".equalsIgnoreCase(literal.getText())) return Types.Boolean;
      return null;
    }
    if (e instanceof HCLNullLiteral) return Types.Null;
    if (e instanceof HCLBooleanLiteral) return Types.Boolean;
    if (e instanceof HCLNumberLiteral) return Types.Number;
    if (e instanceof HCLStringLiteral) return Types.String;
    if (e instanceof HCLHeredocLiteral) return Types.String;
    return null;
  }

  private static final TokenSet UnaryNumberOps = TokenSet.create(
    HILElementTypes.OP_PLUS, HILElementTypes.OP_MINUS,
    HCLElementTypes.OP_PLUS, HCLElementTypes.OP_MINUS
  );
  private static final TokenSet UnaryBooleanOps = TokenSet.create(
    HILElementTypes.OP_NOT,
    HCLElementTypes.OP_NOT
  );

  private static @Nullable HclType doGetType(UnaryExpression<?> e) {
    IElementType sign = e.getOperationSign();
    if (UnaryNumberOps.contains(sign)) return Types.Number;
    if (UnaryBooleanOps.contains(sign)) return Types.Boolean;
    LOG.error("Unexpected operation sign of UnaryExpression: " + sign + "\n" + e.getText());
    return null;
  }

  private static final TokenSet BinaryNumberOps = TokenSet.create(
    HILElementTypes.IL_BINARY_ADDITION_EXPRESSION, HILElementTypes.IL_BINARY_MULTIPLY_EXPRESSION,
    HCLElementTypes.BINARY_ADDITION_EXPRESSION, HCLElementTypes.BINARY_MULTIPLY_EXPRESSION
  );
  private static final TokenSet BinaryBooleanOps = TokenSet.create(
    HILElementTypes.IL_BINARY_RELATIONAL_EXPRESSION, HILElementTypes.IL_BINARY_EQUALITY_EXPRESSION,
    HILElementTypes.IL_BINARY_AND_EXPRESSION, HILElementTypes.IL_BINARY_OR_EXPRESSION,
    HCLElementTypes.BINARY_RELATIONAL_EXPRESSION, HCLElementTypes.BINARY_EQUALITY_EXPRESSION,
    HCLElementTypes.BINARY_AND_EXPRESSION, HCLElementTypes.BINARY_OR_EXPRESSION
  );

  private static @Nullable HclType doGetType(BinaryExpression<?> e) {
    IElementType et = e.getNode().getElementType();
    if (BinaryNumberOps.contains(et)) return Types.Number;
    if (BinaryBooleanOps.contains(et)) return Types.Boolean;
    LOG.error("Unexpected operation sign of BinaryExpression: " + et + "\n" + e.getText());
    return null;
  }

  private static @Nullable HclType doGetType(ConditionalExpression<?> e) {
    BaseExpression first = e.getThen();
    BaseExpression second = e.getOtherwise();
    HclType l = ExtensionsKt.getType(first);
    HclType r = ExtensionsKt.getType(second);

    // There's some strange logic in HIL eval_test.go:
    // > // false expression is type-converted to match true expression
    // > // true expression is type-converted to match false expression if the true expression is string
    if (Objects.equals(l, r)) return l;
    if (l == null) return r;
    if (r == null) return l;
    if (Objects.equals(l, Types.Any) || Objects.equals(r, Types.Any)) return Types.Any;
    if (Objects.equals(l, Types.String)) return r;
    return l;
  }

  private static @Nullable HclType doGetType(CollectionExpression<?> e) {
    if (e instanceof ParameterList<?> parameterList) {
      return doGetType(parameterList);
    }
    else if (e instanceof HCLArray || e instanceof ILArray) {
      Set<@Nullable HclType> innerTypes = new LinkedHashSet<>();
      for (BaseExpression element : e.getElements()) {
        innerTypes.add(ExtensionsKt.getType(element));
      }
      return switch (innerTypes.size()) {
        case 0 -> new ListType(null);
        case 1 -> new ListType(innerTypes.iterator().next());
        default -> {
          HclType common = HclTypeModelKt.getCommonSupertype(innerTypes);
          yield new ListType(common != null ? common : Types.Any);
        }
      };
    }
    else if (e instanceof HCLObject object) {
      Map<String, @Nullable HclType> result = new TreeMap<>();
      // TODO: Consider using TF model instead
      for (HCLProperty prop : object.getPropertyList()) {
        result.put(prop.getName(), ExtensionsKt.getType(prop.getValue()));
      }
      for (HCLBlock block : object.getBlockList()) {
        result.put(block.getName(), ExtensionsKt.getType(block.getObject()));
      }
      return HclTypeModelKt.ObjectType(result);
    }
    else if (e instanceof ILObject object) {
      Map<String, @Nullable HclType> result = new TreeMap<>();
      // TODO: Consider using TF model instead
      for (ILProperty prop : object.getPropertyList()) {
        result.put(prop.getName(), ExtensionsKt.getType(prop.getValue()));
      }
      return HclTypeModelKt.ObjectType(result);
    }
    else {
      LOG.error("Unexpected collection expression type: " + e.getClass().getName() + "\n" + e.getText());
      return null;
    }
  }

  private static @Nullable HclType doGetType(ParameterList<?> e) {
    LOG.error("#getType should not be called for ILParameterList\n" + ((PsiElement)e).getText());
    return null;
  }

  private static @Nullable HclType doGetType(SelectExpression<?> e) {
    // TODO: Implement
    // Possible cases:
    // * for variable reference
    // * count.index, each.key, each.value, self
    // * resource references (single, count, for_each)

    // For now return 'Any' to fix HILOperationTypesMismatchInspection
    HclType fromType = ExtensionsKt.getType(e.getFrom());

    if (isSplatSelection(e)) {
      // "splat", may convert left part to single-element array if it's not list already
      if (fromType instanceof SetType setType) {
        return new ListType(setType.getElements());
      }
      if (HclTypeModelKt.isListType(fromType)) {
        return fromType;
      }
      if (fromType instanceof PrimitiveType || HclTypeModelKt.isObjectType(fromType)) {
        return new ListType(fromType);
      }
      if (ExtensionsKt.isInTerraformFile(e)) {
        if (fromType instanceof ResourceType || fromType instanceof DataSourceType || fromType instanceof ModuleType) {
          return new ListType(fromType);
        }
      }
      return Types.Invalid;
    }

    BaseExpression field = e.getField();
    if (field instanceof HCLNumberLiteral || (field instanceof ILLiteralExpression literal && literal.getNumber() != null)) {
      if (fromType instanceof ObjectType objectType) {
        Map<String, @Nullable HclType> elements = objectType.getElements();
        HclType common = HclTypeModelKt.getCommonSupertype(elements != null ? elements.values() : Collections.emptyList());
        return common != null ? common : Types.Any;
      }
      if (fromType instanceof ListType listType) return orAny(listType.getElements());
      if (fromType instanceof SetType setType) return orAny(setType.getElements());
      if (fromType instanceof MapType mapType) return orAny(mapType.getElements());
    }

    if (ExtensionsKt.isInTerraformFile(e)) {
      if (e instanceof IndexSelectExpression<?>) {
        // supported above or at the end as general selection from ObjectType or MapType
      }
      else if (HILPatterns.IlseFromKnownScope.accepts(e)) {
        Identifier from = (Identifier)e.getFrom(); // type checked by ILSE_FROM_KNOWN_SCOPE
        if (field == null) return Types.Invalid;
        String name = field.getText();
        HCLElement host = ILExpressionBaseKt.getHCLHost(e);
        if (host == null) return Types.Invalid;
        Module module = ExtensionsKt.getTerraformModule(host);
        String fromName = from.getName();
        if ("var".equals(fromName)) {
          List<Variable> variables = module.findVariables(name);
          if (!variables.isEmpty()) {
            Variable variable = variables.get(0);
            if (!PsiTreeUtil.isAncestor(variable.getDeclaration(), e, false)) {
              return orAny(variable.getCombinedType());
            }
          }
          return Types.Any;
        }
        else if ("local".equals(fromName)) {
          Pair<String, HCLProperty> local = module.findLocal(name);
          HCLExpression value = local != null ? local.getSecond().getValue() : null;
          return orAny(value != null ? ExtensionsKt.getType(value) : null);
        }
        else if ("module".equals(fromName)) {
          List<Module> modules = new ArrayList<>();
          for (HCLBlock block : module.getDefinedModules(name)) {
            Module asModule = Module.getAsModuleBlock(block);
            if (asModule != null) modules.add(asModule);
          }
          if (!modules.isEmpty()) {
            Module mod = modules.get(0);
            return mod.getType();
          }
        }
      }
      else if (HILPatterns.IlseNotFromKnownScope.accepts(e)) {
        if (field == null) return Types.Invalid;
        String name = field.getText();
        if (e.getFrom() instanceof Identifier from) {
          // first level select expression, e.g. `aws_instance.x`
          HCLElement host = ILExpressionBaseKt.getHCLHost(e);
          if (host == null) return Types.Invalid;
          Module module = ExtensionsKt.getTerraformModule(host);

          PsiReference[] references = from.getReferences();
          if (references.length != 0) {
            // e.g. for variable reference of dynamic block identifier
            LOG.warn("Element: " + e.getText() + " From-References: " + Arrays.toString(references));
          }
          else {
            // TODO: Support not only resources
            // TODO: Add properties defined in block as well
            List<HCLBlock> resources = module.getDefinedResources(from.getName(), name);
            if (resources.isEmpty()) return Types.Invalid;
            HclType blockType = TfModelHelper.getBlockType(resources.get(0));
            return blockType != null ? blockType : Types.Invalid;
          }
        }
        else if (HILPatterns.IlseFromDataScope.accepts(e.getFrom())) {
          // `data.aws_instance.x`
          if (!(((SelectExpression<?>)e.getFrom()).getField() instanceof Identifier from)) return Types.Invalid;
          HCLElement host = ILExpressionBaseKt.getHCLHost(e);
          if (host == null) return Types.Invalid;
          Module module = ExtensionsKt.getTerraformModule(host);

          List<HCLBlock> dataSources = module.getDefinedDataSources(from.getName(), name);
          if (dataSources.isEmpty()) return Types.Invalid;
          HclType blockType = TfModelHelper.getBlockType(dataSources.get(0));
          return blockType != null ? blockType : Types.Invalid;
        }
        if (fromType instanceof ObjectType objectType) {
          Map<String, @Nullable HclType> elements = objectType.getElements();
          HclType result = elements != null ? elements.get(name) : null;
          return result != null ? result : Types.Invalid;
        }
      }
    }

    String name;
    if (field instanceof LiteralExpression literal) {
      name = literal.getUnquotedText();
    }
    else if (field instanceof Identifier identifier) {
      name = identifier.getName();
    }
    else {
      name = null;
    }
    if (name != null) {
      if (isSplatSelection(e.getFrom())) {
        if (fromType instanceof ListType listType) {
          return new ListType(selectFromMapType(listType.getElements(), name));
        }
        if (fromType instanceof SetType setType) {
          return new SetType(selectFromMapType(setType.getElements(), name));
        }
        // TODO: check other variants
        // TupleType behaves strange in splat operator, sometimes converts to List, sometimes to List<Tuple>
        // ParenthesizedExpression may kinda-break splat operator
      }
      HclType result = selectFromMapType(fromType, name);
      if (result != null) return result;
    }

    return Types.Any;
  }

  private static HclType orAny(@Nullable HclType type) {
    return type != null ? type : Types.Any;
  }

  private static @Nullable HclType selectFromMapType(@Nullable HclType fromType, @Nullable String name) {
    if (fromType instanceof ObjectType objectType) {
      Map<String, @Nullable HclType> elements = objectType.getElements();
      if (elements == null) return Types.Any;
      HclType result = elements.get(name);
      return result != null ? result : Types.Invalid;
    }
    if (fromType instanceof MapType mapType) {
      return orAny(mapType.getElements());
    }
    return null;
  }

  private static boolean isSplatSelection(BaseExpression expr) {
    if (!(expr instanceof SelectExpression<?> select)) return false;
    BaseExpression field = select.getField();
    if (field instanceof Identifier && "*".equals(field.getText())) return true;
    if (field instanceof LiteralExpression literal && "*".equals(literal.getUnquotedText())) return true;
    return false;
  }

  private static @Nullable HclType doGetType(MethodCallExpression<?> e) {
    if (ExtensionsKt.isInTerraformFile(e)) {
      return FunctionsReturnTypeHelper.getType(e);
    }
    return Types.Any;
  }

  private static @Nullable HclType doGetType(ProviderDefinedFunction<?> e) {
    String providerName = UtilKt.getNameOrText(Objects.requireNonNull(e.getProvider()));
    String functionName = UtilKt.getNameOrText(Objects.requireNonNull(e.getFunction()));

    TfFunction function = TypeModelProvider.getModel(e).getProviderFunction(providerName, functionName);
    if (function == null) return Types.Any;
    return function.getReturnType();
  }

  private static @Nullable HclType doGetType(HCLForExpression e) {
    if (e instanceof HCLForObjectExpression forObject) {
      HclType valueType = orAny(ExtensionsKt.getType(forObject.getValue()));
      // Using MapType instead of ObjectType as it'simpossible to determine key names without evaluation
      if (forObject.isGrouping()) {
        return new MapType(new ListType(valueType));
      }
      else {
        return new MapType(valueType);
      }
    }
    else if (e instanceof HCLForArrayExpression forArray) {
      return new ListType(ExtensionsKt.getType(forArray.getExpression()));
    }
    else {
      LOG.error("Unexpected for expression type: " + e.getClass().getName() + "\n" + e.getText());
      return null;
    }
  }

  private static @Nullable HclType doGetType(Identifier e) {
    // TODO: Implement
    // Possible cases:
    // * dynamic block iterator
    if (HCLPsiUtil.isPartOfPropertyKey(e)) {
      return null;
    }
    if (TfPsiPatterns.ForVariable.accepts(e)) {
      HCLForIntro p = (HCLForIntro)Objects.requireNonNull(e.getParent());
      HCLExpression container = p.getContainer();
      HclType containerType = container != null ? ExtensionsKt.getType(container) : null;
      if (containerType == null) return null;
      if ((p.getVar2() == null && p.getVar1() == e) || p.getVar2() == e) {
        // Array element or Object value
        if (containerType instanceof ListType listType) return orAny(listType.getElements());
        if (containerType instanceof SetType setType) return orAny(setType.getElements());
        if (containerType instanceof TupleType tupleType) return orAny(HclTypeModelKt.getCommonSupertype(tupleType.getElements()));
        if (containerType instanceof MapType mapType) return orAny(mapType.getElements());
        if (containerType instanceof ObjectType objectType) {
          Map<String, @Nullable HclType> elements = objectType.getElements();
          Collection<@Nullable HclType> values = elements != null ? elements.values() : Collections.emptyList();
          return orAny(HclTypeModelKt.getCommonSupertype(values));
        }
        return null;
      }
      else {
        // Array index or Object key
        if (HclTypeModelKt.isListType(containerType)) return Types.Number;
        if (HclTypeModelKt.isObjectType(containerType)) return Types.String;
        return null;
      }
    }
    PsiReference[] references = e.getReferences();
    ForVariableDirectReference forVariableReference = null;
    for (PsiReference reference : references) {
      if (reference instanceof ForVariableDirectReference direct) {
        forVariableReference = direct;
        break;
      }
    }
    if (forVariableReference != null) {
      PsiElement resolved = forVariableReference.resolve();
      return resolved instanceof BaseExpression resolvedExpression ? ExtensionsKt.getType(resolvedExpression) : null;
    }
    return Types.Identifier;
  }

  private @Nullable Result<HclType> result(@Nullable HclType type) {
    return type != null ? Result.create(type, e) : null;
  }

  @Override
  public @Nullable Result<HclType> compute() {
    if (e instanceof ParenthesizedExpression<?> x) return result(doGetType(x));
    if (e instanceof LiteralExpression x) return result(doGetType(x));
    if (e instanceof UnaryExpression<?> x) return result(doGetType(x));
    if (e instanceof BinaryExpression<?> x) return result(doGetType(x));
    if (e instanceof ConditionalExpression<?> x) return result(doGetType(x));
    if (e instanceof SelectExpression<?> x) return result(doGetType(x));
    if (e instanceof ProviderDefinedFunction<?> x) return result(doGetType(x));
    if (e instanceof MethodCallExpression<?> x) return result(doGetType(x));
    if (e instanceof ParameterList<?> x) return result(doGetType(x));
    if (e instanceof CollectionExpression<?> x) return result(doGetType(x));

    if (e instanceof Identifier x) return result(doGetType(x));

    if (e instanceof HCLForExpression x) return result(doGetType(x));

    // Errors:
    LOG.error("Unexpected #getType call for " + e.getClass().getName() + "\n" + e.getText());
    return null;
  }

}
