// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.codeinsight;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import consulo.language.Language;
import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionInitializationContext;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionProvider;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.CompletionUtilCore;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiReference;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import consulo.logging.Logger;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.config.codeinsight.TfConfigCompletionContributor;
import org.intellij.terraform.config.codeinsight.TfLookupElementRenderer;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.ContainerType;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.ObjectType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.TfFunction;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.model.TupleType;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLForIntro;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLPsiUtilKt;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.LiteralExpression;
import org.intellij.terraform.hcl.psi.common.SelectExpression;
import org.intellij.terraform.hil.HILImportBlockUtilsKt;
import org.intellij.terraform.hil.HILLanguage;
import org.intellij.terraform.hil.HilContainingBlockType;
import org.intellij.terraform.hil.patterns.HILPatterns;
import org.intellij.terraform.hil.psi.FakeTypeProperty;
import org.intellij.terraform.hil.psi.ForVariableCompletion;
import org.intellij.terraform.hil.psi.ILSelectFromSomethingReferenceProviderKt;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.intellij.terraform.opentofu.codeinsight.EncryptionMethodsCompletionProvider;
import org.intellij.terraform.opentofu.codeinsight.KeyProvidersCompletionProvider;
import org.intellij.terraform.opentofu.codeinsight.OpenTofuCompletionUtilKt;
import org.intellij.terraform.opentofu.patterns.OpenTofuPatterns;
import org.intellij.terraform.terragrunt.codeinsight.TerragruntExpressionCompletionProvider;
import org.intellij.terraform.test.codeinsight.TfTestExpressionCompletionProvider;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

@ExtensionImpl
public class HilCompletionContributor extends CompletionContributor implements DumbAware {
  private static final Logger LOG = Logger.getInstance(HilCompletionContributor.class);

  private final Map<String, SelectFromScopeCompletionProvider> scopeProviders = associateByScope(List.of(
    CountCompletionProvider.INSTANCE,
    ActionCompletionProvider.INSTANCE,
    DataSourceCompletionProvider.INSTANCE,
    EphemeralResourceProvider.INSTANCE,
    LocalsCompletionProvider.INSTANCE,
    ModuleCompletionProvider.INSTANCE,
    PathCompletionProvider.INSTANCE,
    SelfCompletionProvider.INSTANCE,
    TfCompletionProvider.INSTANCE,
    VariableCompletionProvider.INSTANCE,
    KeyProvidersCompletionProvider.INSTANCE,
    EncryptionMethodsCompletionProvider.INSTANCE
  ));

  private static Map<String, SelectFromScopeCompletionProvider> associateByScope(List<SelectFromScopeCompletionProvider> providers) {
    Map<String, SelectFromScopeCompletionProvider> result = new LinkedHashMap<>();
    for (SelectFromScopeCompletionProvider provider : providers) {
      result.put(provider.getScope(), provider);
    }
    return result;
  }

  public HilCompletionContributor() {
    extend(CompletionType.BASIC, HILPatterns.TfMethodPosition, MethodsCompletionProvider.INSTANCE);
    extend(CompletionType.BASIC, HILPatterns.TfMethodPosition, ResourceTypesCompletionProvider.INSTANCE);

    TfTestExpressionCompletionProvider.INSTANCE.registerTo(this);
    TerragruntExpressionCompletionProvider.INSTANCE.registerTo(this);

    extend(CompletionType.BASIC, HilCompletionContributorKt.withLanguages(PlatformPatterns.psiElement(), HILLanguage.INSTANCE, HCLLanguage.INSTANCE)
      .withParent(Identifier.class).withSuperParent(2, HILPatterns.IlseFromKnownScope), new KnownScopeCompletionProvider());
    extend(CompletionType.BASIC, HilCompletionContributorKt.withLanguages(PlatformPatterns.psiElement(), HILLanguage.INSTANCE, HCLLanguage.INSTANCE)
      .withParent(Identifier.class).withSuperParent(2, HILPatterns.IlseNotFromKnownScope), SelectCompletionProvider.INSTANCE);

    extend(CompletionType.BASIC, HILPatterns.VariableTypePosition, VariableTypeCompletionProvider.INSTANCE);
    extend(CompletionType.BASIC, HILPatterns.ForEachIteratorPosition, ForEachIteratorCompletionProvider.INSTANCE);
    extend(CompletionType.BASIC, HILPatterns.InsideForExpressionBody, ForVariableCompletion.INSTANCE);
  }

  @Override
  public Language getLanguage() {
    return HILLanguage.INSTANCE;
  }

  @Override
  public void beforeCompletion(CompletionInitializationContext context) {
    if (!CompletionUtilCore.DUMMY_IDENTIFIER_TRIMMED.equals(context.getDummyIdentifier())) {
      context.setDummyIdentifier(CompletionUtilCore.DUMMY_IDENTIFIER_TRIMMED);
    }
  }

  private static LookupElementBuilder create(String lookupString) {
    return LookupElementBuilder.create(lookupString);
  }

  // findEncryptionBlocksIdsByType returns a lazy collection of lookup elements; accept both Iterable- and Stream-based ports
  private static void addAll(CompletionResultSet result, Iterable<? extends LookupElement> elements) {
    result.addAllElements(elements);
  }

  private static void addAll(CompletionResultSet result, Stream<? extends LookupElement> elements) {
    elements.forEach(result::addElement);
  }

  public abstract static class SelectFromScopeCompletionProvider {
    private final String scope;

    public SelectFromScopeCompletionProvider(String scope) {
      this.scope = scope;
    }

    public String getScope() {
      return scope;
    }

    public abstract void doAddCompletions(
      Identifier identifier,
      CompletionParameters parameters,
      CompletionResultSet result
    );
  }

  public class KnownScopeCompletionProvider implements CompletionProvider {
    @Override
    public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
      PsiElement position = parameters.getPosition();
      if (!(position.getParent() instanceof Identifier parent)) return;
      if (!(parent.getParent() instanceof SelectExpression<?> pp)) return;
      if (!(pp.getFrom() instanceof Identifier from)) return;
      SelectFromScopeCompletionProvider provider = HilCompletionContributor.this.scopeProviders.get(from.getName());
      if (provider == null) return;
      if (LOG.isDebugEnabled()) {
        LOG.debug("HIL.SelectFromScopeCompletionProvider(" + from.getName() + "){position=" + position + ", parent=" + parent + ", pp=" + pp + "}");
      }
      provider.doAddCompletions(parent, parameters, result);
    }
  }

  private static final class VariableCompletionProvider extends SelectFromScopeCompletionProvider {
    static final VariableCompletionProvider INSTANCE = new VariableCompletionProvider();

    private VariableCompletionProvider() {
      super(Constants.HCL_VAR_IDENTIFIER);
    }

    @Override
    public void doAddCompletions(Identifier identifier, CompletionParameters parameters, CompletionResultSet result) {
      List<Variable> variables = HCLPsiUtilKt.getLocalDefinedVariables(identifier);
      for (Variable v : variables) {
        result.addElement(create(v.getName()));
      }
    }
  }

  private static final class SelfCompletionProvider extends SelectFromScopeCompletionProvider {
    static final SelfCompletionProvider INSTANCE = new SelfCompletionProvider();

    private SelfCompletionProvider() {
      super(Constants.HCL_SELF_IDENTIFIER);
    }

    @Override
    public void doAddCompletions(Identifier identifier, CompletionParameters parameters, CompletionResultSet result) {
      HCLBlock resource = HCLPsiUtilKt.getHclBlockForSelfContext(identifier);
      if (resource == null) return;
      for (Map.Entry<String, PropertyOrBlockType> entry : TfModelHelper.getBlockProperties(resource).entrySet()) {
        if (!entry.getKey().equals(Constants.HAS_DYNAMIC_ATTRIBUTES) && entry.getValue().getComputed()) {
          result.addElement(create(entry.getKey()));
        }
      }
    }
  }

  private static final class PathCompletionProvider extends SelectFromScopeCompletionProvider {
    static final PathCompletionProvider INSTANCE = new PathCompletionProvider();

    private static final Set<String> PATH_REFERENCES = new TreeSet<>(List.of("root", "module", "cwd"));

    private PathCompletionProvider() {
      super(Constants.HCL_PATH_IDENTIFIER);
    }

    @Override
    public void doAddCompletions(Identifier identifier, CompletionParameters parameters, CompletionResultSet result) {
      for (String it : PATH_REFERENCES) {
        result.addElement(create(it));
      }
    }
  }

  private static final class CountCompletionProvider extends SelectFromScopeCompletionProvider {
    static final CountCompletionProvider INSTANCE = new CountCompletionProvider();

    private CountCompletionProvider() {
      super(Constants.HCL_COUNT_IDENTIFIER);
    }

    @Override
    public void doAddCompletions(Identifier identifier, CompletionParameters parameters, CompletionResultSet result) {
      if (HCLPsiUtilKt.getContainingResourceOrDataSourceOrModule(ILExpressionBaseKt.getHCLHost(identifier)) == null) return;
      result.addElement(create("index"));
    }
  }

  private static final class TfCompletionProvider extends SelectFromScopeCompletionProvider {
    static final TfCompletionProvider INSTANCE = new TfCompletionProvider();

    private TfCompletionProvider() {
      super(Constants.HCL_TERRAFORM_IDENTIFIER);
    }

    @Override
    public void doAddCompletions(Identifier identifier, CompletionParameters parameters, CompletionResultSet result) {
      result.addElement(create("workspace"));
      if (HCLPsiUtilKt.getContainingResourceOrDataSource(ILExpressionBaseKt.getHCLHost(identifier)) == null) return;
      result.addElement(create("env"));
    }
  }

  private static final class LocalsCompletionProvider extends SelectFromScopeCompletionProvider {
    static final LocalsCompletionProvider INSTANCE = new LocalsCompletionProvider();

    private LocalsCompletionProvider() {
      super(Constants.HCL_LOCAL_IDENTIFIER);
    }

    @Override
    public void doAddCompletions(Identifier identifier, CompletionParameters parameters, CompletionResultSet result) {
      List<String> variables = HCLPsiUtilKt.getDefinedLocalsInModule(identifier);
      for (String v : variables) {
        result.addElement(create(v));
      }
    }
  }

  private static final class ModuleCompletionProvider extends SelectFromScopeCompletionProvider {
    static final ModuleCompletionProvider INSTANCE = new ModuleCompletionProvider();

    private ModuleCompletionProvider() {
      super(Constants.HCL_MODULE_IDENTIFIER);
    }

    @Override
    public void doAddCompletions(Identifier identifier, CompletionParameters parameters, CompletionResultSet result) {
      Module module = HCLPsiUtilKt.getTerraformModule(identifier);
      if (module == null) return;
      List<HCLBlock> modules = module.getDefinedModules();
      for (HCLBlock m : modules) {
        String name = UtilKt.getNameElementUnquoted(m, 1);
        if (name != null) result.addElement(create(name));
      }
    }
  }

  private static List<LookupElement> namesAt(List<HCLBlock> blocks, int index) {
    List<LookupElement> result = new ArrayList<>();
    for (HCLBlock block : blocks) {
      String name = UtilKt.getNameElementUnquoted(block, index);
      if (name != null) result.add(create(name));
    }
    return result;
  }

  private static final class DataSourceCompletionProvider extends SelectFromScopeCompletionProvider {
    static final DataSourceCompletionProvider INSTANCE = new DataSourceCompletionProvider();

    private DataSourceCompletionProvider() {
      super(Constants.HCL_DATASOURCE_IDENTIFIER);
    }

    @Override
    public void doAddCompletions(Identifier identifier, CompletionParameters parameters, CompletionResultSet result) {
      Module module = HCLPsiUtilKt.getTerraformModule(identifier);
      if (module == null) return;

      List<HCLBlock> dataSources = module.getDefinedDataSources();
      result.addAllElements(namesAt(dataSources, 1));
    }
  }

  private static final class EphemeralResourceProvider extends SelectFromScopeCompletionProvider {
    static final EphemeralResourceProvider INSTANCE = new EphemeralResourceProvider();

    private EphemeralResourceProvider() {
      super(Constants.HCL_EPHEMERAL_IDENTIFIER);
    }

    @Override
    public void doAddCompletions(Identifier identifier, CompletionParameters parameters, CompletionResultSet result) {
      Module module = HCLPsiUtilKt.getTerraformModule(identifier);
      if (module == null) return;

      List<HCLBlock> ephemeraResources = module.getDefinedEphemeralResources();
      result.addAllElements(namesAt(ephemeraResources, 1));
    }
  }

  private static final class ActionCompletionProvider extends SelectFromScopeCompletionProvider {
    static final ActionCompletionProvider INSTANCE = new ActionCompletionProvider();

    private ActionCompletionProvider() {
      super(Constants.HCL_ACTION_IDENTIFIER);
    }

    @Override
    public void doAddCompletions(Identifier identifier, CompletionParameters parameters, CompletionResultSet result) {
      PsiFile file = InjectedLanguageManager.getInstance(identifier.getProject()).getTopLevelFile(identifier);
      if (file == null || !(file.getFileType() instanceof TerraformFileType)) return;

      Module module = HCLPsiUtilKt.getTerraformModule(identifier);
      if (module == null) return;
      result.addAllElements(namesAt(module.getDefinedActions(), 1));
    }
  }

  private static final class MethodsCompletionProvider extends TfConfigCompletionContributor.TfCompletionProvider {
    static final MethodsCompletionProvider INSTANCE = new MethodsCompletionProvider();

    @Override
    public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
      PsiElement position = parameters.getPosition();
      if (!(position.getParent() instanceof BaseExpression parent)) return;
      PsiElement leftNWS = HCLPsiUtil.getPrevSiblingNonWhiteSpace(position);
      if (LOG.isDebugEnabled()) {
        LOG.debug("HIL.MethodsCompletionProvider{position=" + position + ", parent=" + parent + ", left=" + position.getPrevSibling() + ", lnws=" + leftNWS + "}");
      }
      // parent is usually HCLIdentifier or so
      HCLProperty property = PsiTreeUtil.getParentOfType(parent, HCLProperty.class, false, HCLBlock.class);
      HCLBlock block = PsiTreeUtil.getParentOfType(parent, HCLBlock.class);
      if (property != null && Objects.equals(property.getNameIdentifier(), parent)) return;
      if (block != null && property != null) {
        boolean isRootBlock = TfPsiPatterns.RootBlock.accepts(block);
        HCLBlock typeBlock = isRootBlock ? block : PsiTreeUtil.getTopmostParentOfType(parent, HCLBlock.class);
        String type = typeBlock != null ? UtilKt.getNameElementUnquoted(typeBlock, 0) : null;

        PsiElement propertyParent = property.getParent();
        if ((propertyParent != null ? propertyParent.getParent() : null) != block) {
          /* Case for:
            (rootBlock,block)module x {
              providers = {
                (property)aws=<caret>
              }
            }
           */
          if (propertyParent instanceof HCLObject && propertyParent.getParent() instanceof HCLProperty outer) {
            property = outer;
          }
        }
        if (!isRootBlock) {
          /* Case for:
            (rootBlock)module x {
              (block)providers {
                (property)aws=<caret>
              }
            }
           */
          if ("providers".equals(block.getFullName()) && "module".equals(type)) return;
        }

        if (needCompletionForBlock(block, property, type)) {
          return;
        }
      }
      TfTypeModel model = TypeModelProvider.getModel(parent);
      List<LookupElement> elements = new ArrayList<>();
      for (TfFunction function : model.getFunctions()) {
        elements.add(TfCompletionUtil.createFunction(function));
      }
      result.addAllElements(elements);
      elements = new ArrayList<>();
      for (TfFunction function : model.getProviderDefinedFunctions()) {
        elements.add(TfCompletionUtil.createFunction(function));
      }
      result.addAllElements(elements);

      elements = new ArrayList<>();
      for (String scope : TfCompletionUtil.GlobalScopes) {
        elements.add(TfCompletionUtil.createScopeLookup(scope));
      }
      result.addAllElements(elements);
      if (HCLPsiUtilKt.getHclBlockForSelfContext(parent) != null) {
        result.addElement(TfCompletionUtil.createScopeLookup(Constants.HCL_SELF_IDENTIFIER));
      }

      HCLElement host = ILExpressionBaseKt.getHCLHost(parent);
      if (host == null) return;
      HCLBlock resourceOrDataSource = HCLPsiUtilKt.getContainingResourceOrDataSourceOrModule(host);
      if (resourceOrDataSource != null) {
        HCLObject object = resourceOrDataSource.getObject();
        if (object != null && object.findProperty("for_each") != null) {
          result.addElement(TfCompletionUtil.createScopeLookup("each"));
        }
        if (object != null && object.findProperty("count") != null) {
          result.addElement(TfCompletionUtil.createScopeLookup("count"));
        }
      }
    }
  }

  private static final class SelectCompletionProvider implements CompletionProvider {
    static final SelectCompletionProvider INSTANCE = new SelectCompletionProvider();

    @Override
    public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
      PsiElement position = parameters.getPosition();

      if (!(position.getParent() instanceof BaseExpression element)) return;
      if (!(element instanceof Identifier) && !(element instanceof LiteralExpression)) return;
      HCLElement host = ILExpressionBaseKt.getHCLHost(element);
      if (host == null) return;

      if (!(element.getParent() instanceof SelectExpression<?> parent)) return;

      BaseExpression expression = ILSelectFromSomethingReferenceProviderKt.getGoodLeftElement(parent, element);
      if (expression == null) return;
      boolean isEachValueProperty = "each.value".equals(Objects.requireNonNull(expression.getParent()).getText());
      HilContainingBlockType contextType = HILImportBlockUtilsKt.guessContainingBlockType(expression);
      PsiReference[] references = HCLPsiUtil.getReferencesSelectAware(expression);
      if (references.length != 0) {
        List<LookupElement> collectedTargets = new ArrayList<>();
        for (PsiReference reference : references) {
          for (PsiElement resolved : ILSelectFromSomethingReferenceProviderKt.resolve(reference, true, false)) {
            collectedTargets.addAll(collectVariants(resolved, false, 2, isEachValueProperty, contextType));
          }
        }
        if (!collectedTargets.isEmpty()) {
          result.addAllElements(collectedTargets);
        }
        return;
      }

      if (expression instanceof Identifier identifier) {
        Module module = ExtensionsKt.getTerraformModule(host);
        String name = identifier.getName();
        if (HILPatterns.IlseDataSource.accepts(parent)) {
          List<HCLBlock> dataSources = module.getDefinedDataSources(name, null);
          result.addAllElements(namesAt(dataSources, 2));
        }
        else if (HILPatterns.IlseEphemeralResource.accepts(parent)) {
          List<HCLBlock> ephemeraResources = module.getDefinedEphemeralResources(name, null);
          result.addAllElements(namesAt(ephemeraResources, 2));
        }
        else if (HILPatterns.IlseAction.accepts(parent)) {
          List<HCLBlock> actions = module.getDefinedActions(name, null);
          result.addAllElements(namesAt(actions, 2));
        }
        else if (OpenTofuPatterns.IlseOpenTofuKeyProvider.accepts(parent)) {
          addAll(result, OpenTofuCompletionUtilKt.findEncryptionBlocksIdsByType(parent, name, OpenTofuPatterns.KeyProviderBlock));
        }
        else if (OpenTofuPatterns.IlseOpenTofuEncryptionMethod.accepts(parent)) {
          addAll(result, OpenTofuCompletionUtilKt.findEncryptionBlocksIdsByType(parent, name, OpenTofuPatterns.EncryptionMethodBlock));
        }
        else {
          List<HCLBlock> resources = module.getDefinedResources(name, null);
          result.addAllElements(namesAt(resources, 2));
        }
      }
    }

    private List<LookupElement> collectVariants(@Nullable PsiElement r, boolean iteratorResolve, int depth) {
      return collectVariants(r, iteratorResolve, depth, false, HilContainingBlockType.UNSPECIFIED);
    }

    private List<LookupElement> collectVariants(@Nullable PsiElement r, boolean iteratorResolve, int depth, boolean isEachValueProperty) {
      return collectVariants(r, iteratorResolve, depth, isEachValueProperty, HilContainingBlockType.UNSPECIFIED);
    }

    private List<LookupElement> collectVariants(@Nullable PsiElement r,
                                                boolean iteratorResolve,
                                                int depth,
                                                boolean isEachValueProperty,
                                                HilContainingBlockType contextType) {
      if (r instanceof HCLBlock block) {
        ArrayList<LookupElement> found = new ArrayList<>();
        getBlockProperties(block, contextType, isEachValueProperty, found);
        return found;
      }
      else if (r instanceof FakeTypeProperty fakeTypeProperty) {
        ArrayList<LookupElement> found = new ArrayList<>();
        collectTypeVariants(fakeTypeProperty.getType(), found);
        return found;
      }
      else if (r instanceof HCLProperty property) {
        HCLExpression value = property.getValue();
        if (value instanceof HCLArray array) {
          List<HCLExpression> elements = new ArrayList<>(array.getElements());
          Collections.reverse(elements);
          List<LookupElement> result = new ArrayList<>();
          for (HCLExpression it : elements) {
            result.addAll(collectVariants(it, false, depth, isEachValueProperty));
          }
          return result;
        }
        else if (value instanceof HCLObject) {
          if (depth > 0) {
            return collectVariants(value, iteratorResolve, depth, isEachValueProperty);
          }
          else {
            return Collections.emptyList();
          }
        }
        else {
          return collectVariantsSelectAware(value, iteratorResolve, depth, isEachValueProperty);
        }
      }
      else if (r instanceof HCLObject object) {
        ArrayList<LookupElement> found = new ArrayList<>();
        if (isEachValueProperty) {
          // IDEA-297901 Need to complete the value of map with each.value context
          for (HCLProperty property : object.getPropertyList()) {
            if (property.getValue() instanceof HCLObject valueObject) {
              for (HCLProperty it : valueObject.getPropertyList()) {
                found.add(create(it.getName()));
              }
            }
          }
        }
        else if (!iteratorResolve) {
          for (HCLProperty it : object.getPropertyList()) {
            found.add(create(it.getName()));
          }
        }
        else if (depth > 0) {
          for (HCLProperty hclProperty : object.getPropertyList()) {
            found.addAll(collectVariants(hclProperty, false, depth - 1));
          }
        }
        for (HCLBlock it : object.getBlockList()) {
          found.add(create(Objects.requireNonNull(UtilKt.getNameElementUnquoted(it, 0))));
        }
        return found;
      }
      else if (r == null) {
        return Collections.emptyList();
      }
      else {
        PsiElement rParent = r.getParent();
        if (rParent instanceof HCLForIntro forIntro && forIntro.getContainer() != r) {
          return collectVariants(forIntro.getContainer(), true, depth, isEachValueProperty);
        }
        else {
          return collectVariantsSelectAware(r, iteratorResolve, depth, isEachValueProperty);
        }
      }
    }

    private List<LookupElement> collectVariantsSelectAware(@Nullable PsiElement value,
                                                           boolean iteratorResolve,
                                                           int depth,
                                                           boolean isEachValueProperty) {
      List<LookupElement> result = new ArrayList<>();
      for (PsiReference ref : HCLPsiUtil.getReferencesSelectAware(value)) {
        for (PsiElement resolved : ILSelectFromSomethingReferenceProviderKt.resolve(ref, false, false)) {
          if (resolved == value) continue;
          result.addAll(collectVariants(resolved, iteratorResolve, depth, isEachValueProperty));
        }
      }
      return result;
    }

    private void getBlockProperties(HCLBlock r, HilContainingBlockType contextType, boolean isEachValueProp, ArrayList<LookupElement> found) {
      if (TfPsiPatterns.VariableRootBlock.accepts(r)) {
        Variable variable = new Variable(r);
        HCLExpression defaultMap = variable.getDefault();
        if (defaultMap instanceof HCLObject defaultObject && !isEachValueProp) {
          handleHCLObject(defaultObject, found);
        }
        collectTypeVariants(variable.getType(), found);
        return;
      }
      else if (TfPsiPatterns.ModuleRootBlock.accepts(r)) {
        Module module = Module.getAsModuleBlock(r);
        if (module != null) {
          // TODO: Add special LookupElementRenderer
          List<String> suitableBlocks = new ArrayList<>();
          switch (contextType) {
            case IMPORT_OR_MOVED_BLOCK -> {
              for (HCLBlock resourceDeclaration : module.getDefinedResources()) {
                suitableBlocks.add(HILImportBlockUtilsKt.getResourceTypeAndName(resourceDeclaration));
              }
            }
            case UNSPECIFIED -> {
              for (HCLBlock it : module.getDefinedOutputs()) {
                suitableBlocks.add(it.getName());
              }
            }
          }
          for (String it : suitableBlocks) {
            found.add(create(it));
          }
        }
        return;
      }
      else if (TfPsiPatterns.OutputRootBlock.accepts(r)) {
        HCLObject object = r.getObject();
        HCLProperty valueProperty = object != null ? object.findProperty(TfTypeModel.ValueProperty.getName()) : null;
        HCLExpression outputValue = valueProperty != null ? valueProperty.getValue() : null;
        if (outputValue instanceof HCLObject outputObject) {
          handleHCLObject(outputObject, found);
        }
        collectTypeVariants(ExtensionsKt.getType(outputValue), found);
        return;
      }
      Map<String, PropertyOrBlockType> properties = new LinkedHashMap<>(TfModelHelper.getBlockProperties(r));
      properties.remove(Constants.HAS_DYNAMIC_ATTRIBUTES);
      Set<String> done = new HashSet<>(properties.keySet());
      for (PropertyOrBlockType it : properties.values()) {
        found.add(create(it.getName()).withRenderer(new TfLookupElementRenderer()));
      }
      HCLObject object = r.getObject();
      if (object != null) {
        for (HCLProperty it : object.getPropertyList()) {
          String name = it.getName();
          if (!done.contains(name)) found.add(create(name));
        }
      }
    }

    private void handleHCLObject(HCLObject objectProperty, ArrayList<LookupElement> found) {
      Set<String> names = new HashSet<>();
      for (HCLProperty it : objectProperty.getPropertyList()) {
        names.add(it.getName());
      }
      for (HCLBlock it : objectProperty.getBlockList()) {
        names.add(it.getName());
      }
      for (String it : names) {
        found.add(create(it));
      }
    }

    private void collectTypeVariants(@Nullable HclType type, ArrayList<LookupElement> found) {
      if (type instanceof ObjectType objectType) {
        Map<String, @Nullable HclType> elements = objectType.getElements();
        if (elements != null) {
          for (String it : elements.keySet()) {
            found.add(create(it));
          }
        }
      }
      else if (type instanceof TupleType tupleType) {
        Set<String> keys = new java.util.LinkedHashSet<>();
        for (HclType it : tupleType.getElements()) {
          if (it instanceof ObjectType objectType) {
            Map<String, @Nullable HclType> elements = objectType.getElements();
            if (elements != null) keys.addAll(elements.keySet());
          }
        }
        for (String it : keys) {
          found.add(create(it));
        }
      }
      else if (type instanceof ContainerType<?> containerType) {
        if (containerType.getElements() instanceof ObjectType objectType) {
          Map<String, @Nullable HclType> elements = objectType.getElements();
          if (elements != null) {
            for (String it : elements.keySet()) {
              found.add(create(it));
            }
          }
        }
      }
    }

  }

  private static final class ResourceTypesCompletionProvider extends TfConfigCompletionContributor.TfCompletionProvider {
    static final ResourceTypesCompletionProvider INSTANCE = new ResourceTypesCompletionProvider();

    @Override
    public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
      PsiElement position = parameters.getPosition();
      if (!(position.getParent() instanceof BaseExpression parent)) return;
      PsiElement leftNWS = HCLPsiUtil.getPrevSiblingNonWhiteSpace(position);
      if (LOG.isDebugEnabled()) {
        LOG.debug("HIL.ResourceTypesCompletionProvider{position=" + position + ", parent=" + parent + ", left=" + position.getPrevSibling() + ", lnws=" + leftNWS + "}");
      }

      HCLElement host = ILExpressionBaseKt.getHCLHost(parent);
      if (host == null) return;

      HCLProperty property = PsiTreeUtil.getParentOfType(parent, HCLProperty.class, false, HCLBlock.class);
      HCLBlock block = PsiTreeUtil.getParentOfType(parent, HCLBlock.class);
      if (property != null && Objects.equals(property.getNameIdentifier(), parent)) return;
      if (block != null && property != null) {
        String type = UtilKt.getNameElementUnquoted(block, 0);
        boolean isRootBlock = TfPsiPatterns.RootBlock.accepts(block);

        PsiElement propertyParent = property.getParent();
        if ((propertyParent != null ? propertyParent.getParent() : null) != block) {
          if (propertyParent instanceof HCLObject && propertyParent.getParent() instanceof HCLProperty outerProp) {
            // Same for 'providers' binding in 'module'
            if ("providers".equals(outerProp.getName()) && "module".equals(type) && isRootBlock) return;
          }
        }
        else {
          if (needCompletionForBlock(block, property, type)) {
            return;
          }
        }
      }

      Module module = ExtensionsKt.getTerraformModule(host);
      List<HCLBlock> resources = module.getDefinedResources();
      TreeSet<String> types = new TreeSet<>();
      for (HCLBlock it : resources) {
        String name = UtilKt.getNameElementUnquoted(it, 1);
        if (name != null) types.add(name);
      }
      List<LookupElement> elements = new ArrayList<>();
      for (String it : types) {
        elements.add(create(it));
      }
      result.addAllElements(elements);
    }
  }
}
