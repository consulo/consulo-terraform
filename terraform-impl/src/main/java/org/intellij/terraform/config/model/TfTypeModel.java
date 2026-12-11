// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.virtualFileSystem.fileType.FileType;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.config.model.local.LocalProviderNamesService;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.*;
import org.intellij.terraform.opentofu.model.EncryptionBlockType;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.intellij.terraform.config.Constants.*;
import java.util.Objects;

public class TfTypeModel {
  private final List<ProvisionerType> provisioners;
  private final List<BackendType> backends;
  private final List<TfFunction> functions;
  private final List<TfFunction> providerDefinedFunctions;

  private final Map<String, ProviderType> providersByFullName;

  private final Map<String, List<ResourceType>> resourcesByProvider;
  private final Map<String, List<DataSourceType>> dataSourcesByProvider;
  private final Map<String, List<EphemeralType>> ephemeralByProvider;
  private final Map<String, List<ActionType>> actionsByProvider;

  public TfTypeModel() {
    this(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
  }

  public TfTypeModel(List<ResourceType> resources,
                     List<DataSourceType> dataSources,
                     List<ProviderType> providers,
                     List<ProvisionerType> provisioners,
                     List<BackendType> backends,
                     List<TfFunction> functions,
                     List<TfFunction> providerDefinedFunctions,
                     List<EphemeralType> ephemeralResources,
                     List<ActionType> actions) {
    this.provisioners = sortedBy(provisioners, ProvisionerType::getType);
    this.backends = sortedBy(backends, BackendType::getType);
    this.functions = sortedBy(functions, TfFunction::getName);
    this.providerDefinedFunctions = sortedBy(providerDefinedFunctions, TfFunction::getName);

    Map<String, ProviderType> byFullName = new LinkedHashMap<>();
    for (ProviderType provider : providers) {
      // minBy { it.tier }: the first provider with the minimal tier wins
      byFullName.merge(provider.getFullName().toLowerCase(Locale.ROOT), provider,
                       (old, candidate) -> candidate.getTier().compareTo(old.getTier()) < 0 ? candidate : old);
    }
    this.providersByFullName = byFullName;

    Set<ProviderType> loadedProviders = new HashSet<>(providersByFullName.values());

    resourcesByProvider = groupByProvider(resources, loadedProviders);
    dataSourcesByProvider = groupByProvider(dataSources, loadedProviders);
    ephemeralByProvider = groupByProvider(ephemeralResources, loadedProviders);
    actionsByProvider = groupByProvider(actions, loadedProviders);
  }

  private static <T> List<T> sortedBy(List<T> list, Function<T, String> key) {
    List<T> result = new ArrayList<>(list);
    result.sort(Comparator.comparing(key));
    return Collections.unmodifiableList(result);
  }

  private static <T extends ProviderDefinedType> Map<String, List<T>> groupByProvider(List<T> types, Set<ProviderType> loadedProviders) {
    Map<String, List<T>> result = new LinkedHashMap<>();
    for (T type : types) {
      if (!loadedProviders.contains(type.getProvider())) continue;
      result.computeIfAbsent(type.getProvider().getFullName().toLowerCase(Locale.ROOT), k -> new ArrayList<>()).add(type);
    }
    return result;
  }

  public List<ProvisionerType> getProvisioners() {
    return provisioners;
  }

  public List<BackendType> getBackends() {
    return backends;
  }

  public List<TfFunction> getFunctions() {
    return functions;
  }

  public List<TfFunction> getProviderDefinedFunctions() {
    return providerDefinedFunctions;
  }

  public Map<String, ProviderType> getProvidersByFullName() {
    return providersByFullName;
  }

  public Map<String, List<ResourceType>> getResourcesByProvider() {
    return resourcesByProvider;
  }

  public Map<String, List<DataSourceType>> getDataSourcesByProvider() {
    return dataSourcesByProvider;
  }

  public Map<String, List<EphemeralType>> getEphemeralByProvider() {
    return ephemeralByProvider;
  }

  public Map<String, List<ActionType>> getActionsByProvider() {
    return actionsByProvider;
  }

  //region model builders (Kotlin named/default arguments)
  private static PropertyType prop(String name,
                                   HclType type,
                                   @Nullable Hint hint,
                                   boolean injectionAllowed,
                                   @Nullable String description,
                                   boolean optional,
                                   boolean required,
                                   boolean computed,
                                   @Nullable String deprecated,
                                   @Nullable List<String> conflictsWith) {
    return new PropertyType(name, type, hint, injectionAllowed, description, null, optional, required, computed, false, deprecated,
                            conflictsWith, false);
  }

  private static PropertyType requiredProp(String name, HclType type) {
    return prop(name, type, null, true, null, true, true, false, null, null);
  }

  private static PropertyType conflictingProp(String name, HclType type, List<String> conflictsWith) {
    return prop(name, type, null, true, null, true, false, false, null, conflictsWith);
  }

  private static PropertyType deprecatedProp(String name, HclType type, String deprecated) {
    return prop(name, type, null, true, null, true, false, false, deprecated, null);
  }

  private static BlockType block(String literal,
                                 int args,
                                 @Nullable String description,
                                 boolean required,
                                 @Nullable List<String> conflictsWith,
                                 Map<String, PropertyOrBlockType> properties) {
    return new BlockType(literal, args, description, null, true, required, false, null, conflictsWith, null, properties);
  }

  private static Map<String, PropertyOrBlockType> props(PropertyOrBlockType... properties) {
    return TfTypeModelKt.toMap(Arrays.asList(properties));
  }
  //endregion

  private static final PropertyType VersionProperty = new PropertyType("version", Types.String, new SimpleValueHint("VersionRange"), false);
  public static final PropertyType TerraformRequiredVersion =
    new PropertyType("required_version", Types.String, new SimpleValueHint("VersionRange"), false);

  private static final PropertyType DependsOnProperty = new PropertyType(
    HCL_DEPENDS_ON_IDENTIFIER,
    Types.Array,
    new ReferenceHint("resource.#name", "data_source.#name", "module.#name", "variable.#name", "ephemeral.#name")
  );
  private static final PropertyType CountProperty = conflictingProp(HCL_COUNT_IDENTIFIER, Types.Number, List.of(HCL_FOR_EACH_IDENTIFIER));
  private static final PropertyType ForEachProperty = conflictingProp(HCL_FOR_EACH_IDENTIFIER, Types.Any, List.of(HCL_COUNT_IDENTIFIER));
  private static final PropertyType ProviderProperty =
    new PropertyType("provider", Types.Any, new ReferenceHint("provider.#type", "provider.#alias"));

  public static final PropertyType DescriptionProperty = new PropertyType("description", Types.String);
  public static final PropertyType SensitiveProperty =
    conflictingProp(HCL_SENSITIVE_IDENTIFIER, Types.Boolean, List.of(HCL_CONST_IDENTIFIER));
  public static final PropertyType NullableProperty = new PropertyType("nullable", Types.Boolean);
  public static final PropertyType ConstProperty = conflictingProp(
    HCL_CONST_IDENTIFIER,
    Types.Boolean,
    List.of(HCL_SENSITIVE_IDENTIFIER, HCL_EPHEMERAL_IDENTIFIER)
  );
  public static final PropertyType DeprecatedProperty = new PropertyType("deprecated", Types.Boolean);

  public static final BlockType Atlas = new BlockType(HCL_ATLAS_IDENTIFIER, 0, props(
    prop("name", Types.String, null, false, null, true, true, false, null, null)));
  public static final BlockType Module = new BlockType(HCL_MODULE_IDENTIFIER, 1, props(
    prop(HCL_SOURCE_IDENTIFIER, Types.String, new SimpleValueHint("Url"), true, null, true, true, false, null, null),
    VersionProperty,
    CountProperty,
    DependsOnProperty,
    ForEachProperty,
    new PropertyType("providers", new MapType(Types.String)),
    new PropertyType("ignore_nested_deprecations", Types.Boolean)
  ));

  public static final PropertyType ErrorMessageProperty = new PropertyType(HCL_ERROR_MESSAGE_IDENTIFIER, Types.String);
  public static final PropertyType ConditionProperty = new PropertyType(HCL_CONDITION_IDENTIFIER, Types.Boolean, null, false);
  public static final PropertyType TypeProperty = new PropertyType(HCL_TYPE_IDENTIFIER, Types.Any, null, false);
  public static final PropertyType VariableDefault = new PropertyType(HCL_DEFAULT_IDENTIFIER, Types.Any);
  public static final BlockType VariableValidation = new BlockType(HCL_VALIDATION_IDENTIFIER, 0, props(
    ConditionProperty,
    ErrorMessageProperty
  ));
  public static final PropertyType EphemeralProperty =
    conflictingProp(HCL_EPHEMERAL_IDENTIFIER, Types.Boolean, List.of(HCL_CONST_IDENTIFIER));
  public static final BlockType Variable = new BlockType(HCL_VARIABLE_IDENTIFIER, 1, props(
    TypeProperty,
    VariableDefault,
    DescriptionProperty,
    VariableValidation,
    SensitiveProperty,
    NullableProperty,
    EphemeralProperty,
    ConstProperty,
    DeprecatedProperty
  ));

  public static final BlockType Connection = new BlockType(HCL_CONNECTION_IDENTIFIER, 0, props(
    prop(HCL_TYPE_IDENTIFIER, Types.String, null, true,
         "The connection type that should be used. Valid types are \"ssh\" and \"winrm\" This defaults to \"ssh\".",
         true, false, false, null, null),
    new PropertyType("user", Types.String),
    new PropertyType("password", Types.String),
    new PropertyType("host", Types.String),
    new PropertyType("port", Types.Number),
    new PropertyType("timeout", Types.String),
    new PropertyType("script_path", Types.String)
  ));
  public static final Map<String, PropertyOrBlockType> ConnectionPropertiesSSH = props(
    // ssh
    deprecatedProp("key_file", Types.String, "Use 'private_key'"),
    new PropertyType("private_key", Types.String),
    new PropertyType("agent", Types.Boolean),

    // bastion ssh
    new PropertyType("bastion_host", Types.String),
    new PropertyType("bastion_port", Types.Number),
    new PropertyType("bastion_user", Types.String),
    new PropertyType("bastion_password", Types.String),
    new PropertyType("bastion_private_key", Types.String),
    deprecatedProp("bastion_key_file", Types.String, "Use 'bastion_private_key'")
  );
  public static final Map<String, PropertyOrBlockType> ConnectionPropertiesWinRM = props(
    // winrm
    new PropertyType("https", Types.Boolean),
    new PropertyType("insecure", Types.Boolean),
    new PropertyType("cacert", Types.String)
  );

  public static final BlockType PreconditionBlock =
    new BlockType(HCL_PRECONDITION_BLOCK_IDENTIFIER, 0, props(ConditionProperty, ErrorMessageProperty));
  public static final BlockType PostconditionBlock =
    new BlockType(HCL_POSTCONDITION_BLOCK_IDENTIFIER, 0, props(ConditionProperty, ErrorMessageProperty));

  public static final PropertyType ValueProperty = requiredProp("value", Types.Any);
  public static final BlockType Output = new BlockType(HCL_OUTPUT_IDENTIFIER, 1, props(
    TypeProperty,
    ValueProperty,
    DescriptionProperty,
    SensitiveProperty,
    EphemeralProperty,
    DependsOnProperty,
    DeprecatedProperty,
    PreconditionBlock
  ));

  public static final BlockType ResourceLifecycle =
    block(HCL_LIFECYCLE_IDENTIFIER, 0, "Defines a piece of infrastructure and specifies the settings for Terraform to create it with", false,
          null, props(
        new PropertyType("create_before_destroy", Types.Boolean),
        new PropertyType("prevent_destroy", Types.Boolean),
        new PropertyType("ignore_changes", new ListType(Types.Any)),
        new PropertyType("replace_triggered_by", new ListType(Types.Any)),
        new BlockType("action_trigger", 0, props(
          requiredProp("events", Types.Array),
          ConditionProperty,
          requiredProp("actions", Types.Array)
        )),
        PreconditionBlock,
        PostconditionBlock
      ));
  public static final BlockType AbstractResourceProvisioner = new BlockType(HCL_PROVISIONER_IDENTIFIER, 1, props(
    Connection
  ));

  public static final BlockType AbstractResourceDynamicContent = block(HCL_DYNAMIC_BLOCK_CONTENT_IDENTIFIER, 0, null, true, null, Map.of());
  public static final BlockType ResourceDynamic = new BlockType(HCL_DYNAMIC_BLOCK_IDENTIFIER, 1, props(
    requiredProp(HCL_FOR_EACH_IDENTIFIER, Types.Any),
    new PropertyType("labels", Types.Array),
    new PropertyType("iterator", Types.Identifier),
    AbstractResourceDynamicContent
  ));

  public static final BlockType AbstractResource = new BlockType(HCL_RESOURCE_IDENTIFIER, 2, props(
    prop(HCL_ID_IDENTIFIER, Types.String, null, false, "A unique ID for this resource", false, false, true, null, null),
    CountProperty,
    ForEachProperty,
    DependsOnProperty,
    ProviderProperty,
    ResourceLifecycle,
    ResourceDynamic,
    // Also may have connection? and provisioner+ blocks
    Connection,
    AbstractResourceProvisioner
  ));

  private static final BlockType ConditionalLifecycle = new BlockType(HCL_LIFECYCLE_IDENTIFIER, 0, props(
    PreconditionBlock, PostconditionBlock
  ));

  public static final BlockType AbstractEphemeralResource = new BlockType(HCL_EPHEMERAL_IDENTIFIER, 2, props(
    DependsOnProperty,
    CountProperty,
    ForEachProperty,
    ProviderProperty,
    ConditionalLifecycle
  ));

  public static final BlockType AbstractDataSource = new BlockType(HCL_DATASOURCE_IDENTIFIER, 2, props(
    prop(HCL_ID_IDENTIFIER, Types.String, null, false, "A unique ID for this data source", false, false, true, null, null),
    CountProperty,
    ForEachProperty,
    DependsOnProperty,
    ConditionalLifecycle,
    ProviderProperty
  ));

  public static final BlockType AbstractProvider = block(HCL_PROVIDER_IDENTIFIER, 1, null, false, null, props(
    new PropertyType("alias", Types.String, null, false),
    VersionProperty
  ));
  public static final BlockType AbstractBackend = new BlockType(HCL_BACKEND_IDENTIFIER, 1);

  public static final BlockType Action = new BlockType(HCL_ACTION_IDENTIFIER, 2, props(
    new BlockType(HCL_CONFIG_IDENTIFIER),
    CountProperty,
    ForEachProperty,
    ProviderProperty
  )) {
    @Override
    public boolean canBeUsedIn(FileType fileType) {
      return TerraformFileType.INSTANCE.equals(fileType);
    }
  };

  public static final PropertyType FromProperty = requiredProp("from", Types.Identifier);
  public static final PropertyType ToProperty = requiredProp("to", Types.Identifier);
  public static final BlockType Moved = new BlockType(HCL_MOVED_BLOCK_IDENTIFIER, 0, props(FromProperty, ToProperty));
  public static final BlockType Cloud = new BlockType(HCL_CLOUD_IDENTIFIER, 0, props(
    requiredProp("organization", Types.String),
    block(HCL_WORKSPACES_BLOCK_IDENTIFIER, 0, null, true, null, props(
      conflictingProp("name", Types.String, List.of("tags")),
      conflictingProp("tags", new ListType(Types.String), List.of("name"))
    )),
    new PropertyType("hostname", Types.String),
    new PropertyType("token", Types.String)
  ));
  public static final BlockType RequiredProviders = new BlockType(HCL_TERRAFORM_REQUIRED_PROVIDERS);
  public static final BlockType Terraform = new BlockType(HCL_TERRAFORM_IDENTIFIER, 0, props(
    TerraformRequiredVersion,
    RequiredProviders,
    new BlockType("provider_meta", 1),
    new EncryptionBlockType(),
    Cloud,
    AbstractBackend,
    new PropertyType("experiments", Types.Array)
  ));
  public static final BlockType Locals = new BlockType(HCL_LOCALS_IDENTIFIER);
  public static final BlockType Import = new BlockType(HCL_IMPORT_IDENTIFIER, 0, props(
    ToProperty,
    prop(HCL_ID_IDENTIFIER, Types.String, null, true, null, true, true, false, null, List.of("identity")),
    block("identity", 0, null, false, List.of(HCL_ID_IDENTIFIER), Map.of()),
    prop("provider", Types.String, null, true, null, true, false, false, null, null),
    ForEachProperty
  ));

  public static final BlockType AssertBlock =
    block(HCL_ASSERT_BLOCK_IDENTIFIER, 0, null, true, null, props(ConditionProperty, ErrorMessageProperty));

  public static final BlockType CheckBlock = new BlockType(HCL_CHECK_BLOCK_IDENTIFIER, 1, props(AbstractDataSource, AssertBlock));

  private static final BlockType RemovedLifecycle = block(HCL_LIFECYCLE_IDENTIFIER, 0, null, true, null, props(
    new PropertyType("destroy", Types.Boolean)
  ));
  public static final BlockType RemovedBlock = new BlockType(HCL_REMOVED_BLOCK_IDENTIFIER, 0, props(FromProperty, RemovedLifecycle));

  private static final List<BlockType> RootBlocks = sortedBy(List.of(
    Action,
    AbstractDataSource,
    AbstractEphemeralResource,
    AbstractProvider,
    AbstractResource,
    Atlas,
    CheckBlock,
    Import,
    Locals,
    Module,
    Moved,
    Output,
    RemovedBlock,
    Terraform,
    Variable
  ), BlockType::getLiteral);

  private static final Map<String, BlockType> RootBlocksMap =
    RootBlocks.stream().collect(Collectors.toMap(BlockType::getLiteral, it -> it, (a, b) -> b, LinkedHashMap::new));

  public static List<BlockType> getAllRootBlocks(FileType fileType) {
    return RootBlocks.stream().filter(it -> it.canBeUsedIn(fileType)).toList();
  }

  public static @Nullable BlockType findRootBlock(String type, HCLElement element) {
    FileType fileType = Objects.requireNonNull(element.getContainingFile()).getOriginalFile().getFileType();
    BlockType blockType = RootBlocksMap.get(type);
    return blockType != null && blockType.canBeUsedIn(fileType) ? blockType : null;
  }

  public static String getResourcePrefix(String identifier) {
    String[] stringList = identifier.split("_", 2);
    return stringList.length < 2 ? identifier : stringList[0];
  }

  public static String getResourceName(String identifier) {
    String[] stringList = identifier.split("_", 2);
    return stringList.length < 2 ? identifier : stringList[1];
  }

  @RequiredReadAction
  public static Map<String, String> collectProviderLocalNames(PsiElement psiElement) {
    LocalProviderNamesService providerNamesService = LocalProviderNamesService.getInstance();
    PsiDirectory containingDir = getContainingDir(psiElement);
    if (containingDir == null) return Map.of();
    Map<String, String> result = new LinkedHashMap<>();
    for (PsiFile file : containingDir.getFiles()) {
      if (!UtilKt.isTfOrTofuPsiFile(file)) continue;
      Map<String, String> data = providerNamesService.getProvidersNamesGist().getFileData(file);
      if (data != null) result.putAll(data);
    }
    return result;
  }

  private static @Nullable PsiDirectory getContainingDir(@Nullable PsiElement psiElement) {
    if (psiElement == null) return null;
    PsiFile file = HclTypeModelKt.getContainingFile(psiElement);
    PsiDirectory containingDir = file != null ? file.getParent() : null;
    if (containingDir == null) return null;
    return containingDir.isDirectory() ? containingDir : null;
  }

  @RequiredReadAction
  public static @Nullable HCLBlock getTerraformBlockInModule(@Nullable PsiFile psiFile) {
    if (!(psiFile instanceof HCLFile hclFile)) return null;
    Module tfModule = ExtensionsKt.getTerraformModule(hclFile);
    return tfModule.getTerraformBlockWithProvidersOrFirst();
  }

  private static <T> @Nullable T findBinary(List<T> list, String elt, Function<T, String> k) {
    int index = findIndexBinary(list, elt, k);
    return index != -1 ? list.get(index) : null;
  }

  private static <T> int findIndexBinary(List<T> list, String elt, Function<T, String> k) {
    int low = 0;
    int high = list.size() - 1;

    while (low <= high) {
      int mid = (low + high) >>> 1;
      T midVal = list.get(mid);
      int cmp = k.apply(midVal).compareTo(elt);
      if (cmp < 0) {
        low = mid + 1;
      }
      else if (cmp > 0) {
        high = mid - 1;
      }
      else {
        return mid;
      }
    }
    return -1;
  }

  private String getProviderNameForIdentifier(String identifier, @Nullable PsiElement psiElement) {
    Map<String, String> localNames = psiElement != null ? collectProviderLocalNames(psiElement) : Map.of();
    String providerShortName = isProviderTypeDefined(psiElement);
    if (providerShortName == null) providerShortName = getResourcePrefix(identifier);
    String providerFullName = localNames.get(providerShortName);
    if (providerFullName == null) {
      for (String namespace : Constants.OfficialProvidersNamespace) {
        String candidate = namespace + "/" + providerShortName;
        if (providersByFullName.containsKey(candidate)) {
          providerFullName = candidate;
          break;
        }
      }
    }
    if (providerFullName == null) {
      providerFullName = "hashicorp/" + providerShortName; //The last resort
    }
    return providerFullName.toLowerCase(Locale.ROOT);
  }

  private static @Nullable String isProviderTypeDefined(@Nullable PsiElement psiElement) {
    if (psiElement == null || !TfPsiPatterns.ProviderDefinedHclBlocks.accepts(psiElement)) {
      return null;
    }

    HCLObject hclObject = PsiTreeUtil.getChildOfType(psiElement, HCLObject.class);
    if (hclObject == null) return null;
    HCLProperty property = hclObject.findProperty(HCL_PROVIDER_IDENTIFIER);
    HCLExpression value = property != null ? property.getValue() : null;
    if (value == null) return null;
    String first = value.getText().trim().split("\\.", -1)[0];
    return first.isEmpty() ? null : first;
  }

  public @Nullable ResourceType getResourceType(String name) {
    return getResourceType(name, null);
  }

  public @Nullable ResourceType getResourceType(String name, @Nullable PsiElement psiElement) {
    return lookupType(name, psiElement, resourcesByProvider, this::allResources);
  }

  public @Nullable DataSourceType getDataSourceType(String name) {
    return getDataSourceType(name, null);
  }

  public @Nullable DataSourceType getDataSourceType(String name, @Nullable PsiElement psiElement) {
    return lookupType(name, psiElement, dataSourcesByProvider, this::allDataSources);
  }

  public @Nullable EphemeralType getEphemeralType(String name) {
    return getEphemeralType(name, null);
  }

  public @Nullable EphemeralType getEphemeralType(String name, @Nullable PsiElement psiElement) {
    return lookupType(name, psiElement, ephemeralByProvider, this::allEphemeralResources);
  }

  public @Nullable ActionType getActionType(String name) {
    return getActionType(name, null);
  }

  public @Nullable ActionType getActionType(String name, @Nullable PsiElement psiElement) {
    return lookupType(name, psiElement, actionsByProvider, this::allActions);
  }

  private <T extends ProviderDefinedType> @Nullable T lookupType(String name,
                                                                 @Nullable PsiElement psiElement,
                                                                 Map<String, List<T>> typesMap,
                                                                 Supplier<List<T>> allTypes) {
    String providerName = getProviderNameForIdentifier(name, psiElement);

    // Try to find the type in the provider-specific map first
    List<T> typesCollection = typesMap.get(providerName);
    if (typesCollection == null) return null;

    // Fallback: if not found, search across all types
    // In most cases (approx. 95%), the type will be found via the provider-specific map,
    // so the fallback search should have minimal performance impact.
    for (T type : typesCollection) {
      if (type.getType().equals(name)) return type;
    }
    for (T type : allTypes.get()) {
      if (type.getType().equals(name)) return type;
    }
    return null;
  }

  public @Nullable ProviderType getProviderType(String name) {
    return getProviderType(name, null);
  }

  public @Nullable ProviderType getProviderType(String name, @Nullable PsiElement psiElement) {
    String providerName = getProviderNameForIdentifier(name, psiElement);
    return providersByFullName.get(providerName);
  }

  public @Nullable ProvisionerType getProvisionerType(String name) {
    return findBinary(provisioners, name, ProvisionerType::getType);
  }

  public @Nullable BackendType getBackendType(String name) {
    return findBinary(backends, name, BackendType::getType);
  }

  public @Nullable TfFunction getFunction(String name) {
    return findBinary(functions, name, TfFunction::getName);
  }

  public @Nullable TfFunction getProviderFunction(String provider, String functionName) {
    for (TfFunction function : providerDefinedFunctions) {
      if (function.getName().equals(functionName) && provider.equals(function.getProviderType())) return function;
    }
    return null;
  }

  public @Nullable PropertyOrBlockType getByFQN(String fqn) {
    return getByFQN(fqn, null);
  }

  public @Nullable PropertyOrBlockType getByFQN(String fqn, @Nullable PsiElement psiElement) {
    List<String> parts = Arrays.asList(fqn.split("\\.", -1));
    if (parts.size() < 2) return null;
    String first = parts.get(0);
    BlockType second;
    if (HCL_RESOURCE_IDENTIFIER.equals(first)) {
      second = getResourceType(parts.get(1), psiElement);
    }
    else if (HCL_DATASOURCE_IDENTIFIER.equals(first)) {
      second = getDataSourceType(parts.get(1), psiElement);
    }
    else {
      second = null;
    }
    if (second == null) return null;
    if (parts.size() == 2) return second;
    return find(second, parts.subList(2, parts.size()));
  }

  private @Nullable PropertyOrBlockType find(BlockType block, List<String> parts) {
    if (parts.isEmpty()) return null;
    PropertyOrBlockType pobt = block.getProperties().get(parts.get(0));
    if (pobt == null) return null;
    if (pobt instanceof PropertyType) {
      return parts.size() == 1 ? pobt : null;
    }
    else if (pobt instanceof BlockType blockType) {
      return parts.size() == 1 ? pobt : find(blockType, parts.subList(1, parts.size()));
    }
    return null;
  }

  private static <T> List<T> flatten(Map<String, List<T>> map) {
    List<T> result = new ArrayList<>();
    for (List<T> list : map.values()) {
      result.addAll(list);
    }
    return result;
  }

  public List<ResourceType> allResources() {
    return flatten(resourcesByProvider);
  }

  public List<DataSourceType> allDataSources() {
    return flatten(dataSourcesByProvider);
  }

  public List<ProviderType> allProviders() {
    return new ArrayList<>(providersByFullName.values());
  }

  public List<EphemeralType> allEphemeralResources() {
    return flatten(ephemeralByProvider);
  }

  public List<ActionType> allActions() {
    return flatten(actionsByProvider);
  }
}
