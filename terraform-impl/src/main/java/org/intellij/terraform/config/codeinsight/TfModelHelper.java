// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.codeinsight;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.logging.Logger;
import consulo.virtualFileSystem.fileType.FileType;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.model.ActionType;
import org.intellij.terraform.config.model.BackendType;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.DataSourceType;
import org.intellij.terraform.config.model.EphemeralType;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.HclTypeModelKt;
import org.intellij.terraform.config.model.ListType;
import org.intellij.terraform.config.model.MapType;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.ModuleType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.ProviderType;
import org.intellij.terraform.config.model.ProvisionerType;
import org.intellij.terraform.config.model.ResourceType;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.opentofu.model.OpenTofuTypeModelKt;
import org.intellij.terraform.opentofu.patterns.OpenTofuPatterns;
import org.intellij.terraform.stack.component.TfComponentFileType;
import org.intellij.terraform.stack.component.TfComponentHelper;
import org.intellij.terraform.stack.deployment.TfDeployFileType;
import org.intellij.terraform.stack.deployment.TfDeployHelper;
import org.intellij.terraform.terragrunt.TerragruntFileType;
import org.intellij.terraform.terragrunt.codeinsight.TerragruntUnitHelper;
import org.intellij.terraform.test.TfTestFileType;
import org.intellij.terraform.test.codeinsight.TfTestHelper;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public final class TfModelHelper {
  private static final Logger LOG = Logger.getInstance(TfModelHelper.class);

  private TfModelHelper() {
  }

  public static Map<String, PropertyOrBlockType> getBlockProperties(HCLBlock block) {
    FileType fileType = Objects.requireNonNull(block.getContainingFile()).getOriginalFile().getFileType();
    Map<String, PropertyOrBlockType> blockProperties;
    if (fileType == TfComponentFileType.INSTANCE) {
      blockProperties = TfComponentHelper.getBlockProperties(block);
    }
    else if (fileType == TfDeployFileType.INSTANCE) {
      blockProperties = TfDeployHelper.getBlockProperties(block);
    }
    else if (fileType == TerragruntFileType.INSTANCE) {
      blockProperties = TerragruntUnitHelper.getBlockProperties(block);
    }
    else if (fileType == TfTestFileType.INSTANCE) {
      blockProperties = TfTestHelper.getBlockProperties(block);
    }
    else {
      blockProperties = getBlockPropertiesInternal(block);
    }
    Map<String, PropertyOrBlockType> result = new LinkedHashMap<>();
    for (Map.Entry<String, PropertyOrBlockType> entry : blockProperties.entrySet()) {
      if (entry.getValue().canBeUsedIn(fileType)) {
        result.put(entry.getKey(), entry.getValue());
      }
    }
    return result;
  }

  private static Map<String, PropertyOrBlockType> getBlockPropertiesInternal(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 0);
    if (type == null) return Map.of();
    // Special case for 'backend' blocks, since it's located not in root

    if (TfPsiPatterns.Backend.accepts(block)) return getBackendProperties(block);
    if (TfPsiPatterns.DynamicBlockContent.accepts(block)) {
      HCLBlock dynamic = PsiTreeUtil.getParentOfType(block, HCLBlock.class, true);
      if (dynamic == null) return Map.of();

      HCLBlock origin = PsiTreeUtil.getParentOfType(dynamic, HCLBlock.class, true);
      if (origin == null) return Map.of();
      // origin is either ResourceRootBlock, DataSourceRootBlock, ProviderRootBlock or ProvisionerBlock
      if (!(getBlockProperties(origin).get(dynamic.getName()) instanceof BlockType blockType)) return Map.of();
      return blockType.getProperties();
    }
    if (TfPsiPatterns.DynamicBlock.accepts(block)) return TfTypeModel.ResourceDynamic.getProperties();
    if (TfPsiPatterns.ProvisionerBlock.accepts(block)) return getProvisionerProperties(block);
    if (TfPsiPatterns.ResourceLifecycleBlock.accepts(block)) return TfTypeModel.ResourceLifecycle.getProperties();
    if (TfPsiPatterns.ResourceConnectionBlock.accepts(block)) return getConnectionProperties(block);
    if (TfPsiPatterns.ActionConfigBlock.accepts(block)) return getActionConfigProperties(block);
    if (OpenTofuPatterns.KeyProviderBlock.accepts(block)) return OpenTofuTypeModelKt.getEncryptionKeyProviderProperties(block);
    if (OpenTofuPatterns.EncryptionMethodBlock.accepts(block)) return OpenTofuTypeModelKt.getEncryptionMethodProperties(block);
    if (!(block.getParent() instanceof PsiFile)) return traverseParentBlockProperties(block, type);

    return switch (type) {
      case Constants.HCL_PROVIDER_IDENTIFIER -> getProviderProperties(block);
      case Constants.HCL_RESOURCE_IDENTIFIER -> getResourceProperties(block);
      case Constants.HCL_DATASOURCE_IDENTIFIER -> getDataSourceProperties(block);
      case Constants.HCL_EPHEMERAL_IDENTIFIER -> getEphemeralProperties(block);
      case Constants.HCL_MODULE_IDENTIFIER -> getModuleProperties(block);
      default -> {
        BlockType rootBlock = TfTypeModel.findRootBlock(type, block);
        yield rootBlock != null ? rootBlock.getProperties() : Map.of();
      }
    };
  }

  public static @Nullable BlockType getAbstractBlockType(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 0);
    if (type == null) return null;
    if (block.getParent() instanceof PsiFile) {
      return TfTypeModel.findRootBlock(type, block);
    }

    // non-root blocks, match using patterns
    if (TfPsiPatterns.Backend.accepts(block)) return TfTypeModel.AbstractBackend;
    if (TfPsiPatterns.DynamicBlock.accepts(block)) return TfTypeModel.ResourceDynamic;
    if (TfPsiPatterns.DynamicBlockContent.accepts(block)) return TfTypeModel.AbstractResourceDynamicContent;
    if (TfPsiPatterns.ProvisionerBlock.accepts(block)) return TfTypeModel.AbstractResourceProvisioner;
    if (TfPsiPatterns.ResourceLifecycleBlock.accepts(block)) return TfTypeModel.ResourceLifecycle;
    if (TfPsiPatterns.ResourceConnectionBlock.accepts(block)) return TfTypeModel.Connection;
    return null;
  }

  public static @Nullable HclType getBlockType(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 0);
    if (type == null) return null;

    // non-root blocks, match using patterns
    if (TfPsiPatterns.Backend.accepts(block)) {
      BlockType fallback = TfTypeModel.AbstractBackend;
      String name = UtilKt.getNameElementUnquoted(block, 1);
      if (name == null) return fallback;
      BackendType backendType = TypeModelProvider.getModel(block).getBackendType(name);
      return backendType != null ? backendType : fallback;
    }
    if (TfPsiPatterns.DynamicBlockContent.accepts(block)) {
      BlockType fallback = TfTypeModel.AbstractResourceDynamicContent;
      HCLBlock dynamic = PsiTreeUtil.getParentOfType(block, HCLBlock.class, true);
      if (dynamic == null) return fallback;

      HCLBlock origin = PsiTreeUtil.getParentOfType(dynamic, HCLBlock.class, true);
      if (origin == null) return fallback;
      // origin is either ResourceRootBlock, DataSourceRootBlock, ProviderRootBlock or ProvisionerBlock
      return getBlockProperties(origin).get(dynamic.getName()) instanceof BlockType blockType ? blockType : fallback;
    }
    if (TfPsiPatterns.DynamicBlock.accepts(block)) {
      // TODO: consider more specific content instead of AbstractResourceDynamicContent
      return TfTypeModel.ResourceDynamic;
    }
    if (TfPsiPatterns.ProvisionerBlock.accepts(block)) {
      BlockType fallback = TfTypeModel.AbstractResourceProvisioner;
      String name = UtilKt.getNameElementUnquoted(block, 1);
      if (name == null) return fallback;
      return TypeModelProvider.getModel(block).getProvisionerType(name);
    }
    if (TfPsiPatterns.ResourceLifecycleBlock.accepts(block)) {
      return TfTypeModel.ResourceLifecycle;
    }
    if (TfPsiPatterns.ResourceConnectionBlock.accepts(block)) {
      return TfTypeModel.Connection;
    }

    BlockType rootBlock = TfTypeModel.findRootBlock(type, block);
    if (rootBlock == null || !(block.getParent() instanceof PsiFile)) {
      return null;
    }

    if (type.equals(Constants.HCL_PROVIDER_IDENTIFIER)) {
      BlockType fallback = TfTypeModel.AbstractProvider;
      String name = UtilKt.getNameElementUnquoted(block, 1);
      if (name == null) return fallback;
      ProviderType providerType = TypeModelProvider.getModel(block).getProviderType(name, block);
      return providerType != null ? providerType : fallback;
    }
    if (type.equals(Constants.HCL_RESOURCE_IDENTIFIER)) {
      BlockType fallback = TfTypeModel.AbstractResource;
      String name = UtilKt.getNameElementUnquoted(block, 1);
      if (name == null) return wrapIfCountForEach(fallback, block);
      ResourceType resourceType = TypeModelProvider.getModel(block).getResourceType(name, block);
      return wrapIfCountForEach(resourceType != null ? resourceType : fallback, block);
    }
    if (type.equals(Constants.HCL_DATASOURCE_IDENTIFIER)) {
      BlockType fallback = TfTypeModel.AbstractDataSource;
      String name = UtilKt.getNameElementUnquoted(block, 1);
      if (name == null) return wrapIfCountForEach(fallback, block);
      DataSourceType dataSourceType = TypeModelProvider.getModel(block).getDataSourceType(name, block);
      return wrapIfCountForEach(dataSourceType != null ? dataSourceType : fallback, block);
    }
    if (type.equals(Constants.HCL_MODULE_IDENTIFIER)) {
      BlockType fallback = TfTypeModel.Module;
      String name = UtilKt.getNameElementUnquoted(block, 1);
      if (name == null) return fallback;
      Module module = Module.getAsModuleBlock(block);
      if (module == null) return fallback;
      Map<String, @Nullable HclType> result = new HashMap<>();

      List<HCLBlock> outputs = module.getDefinedOutputs();
      for (HCLBlock output : outputs) {
        HCLObject outputObject = output.getObject();
        HCLProperty valueProperty = outputObject != null ? outputObject.findProperty("value") : null;
        HCLExpression value = valueProperty != null ? valueProperty.getValue() : null;
        HclType valueType = ExtensionsKt.getType(value);
        result.put(output.getName(), valueType != null ? valueType : Types.Any);
      }

      // TODO: Should variables be in type?
      List<Variable> variables = module.getAllVariables();
      for (Variable variable : variables) {
        result.put(variable.getName(), variable.getCombinedType());
      }

      List<PropertyOrBlockType> properties = new ArrayList<>();
      for (Map.Entry<String, @Nullable HclType> entry : result.entrySet()) {
        properties.add(new PropertyType(entry.getKey(), entry.getValue() != null ? entry.getValue() : Types.Any));
      }
      return new ModuleType(name, properties);
    }
    if (type.equals(Constants.HCL_TERRAFORM_IDENTIFIER)) {
      return TfTypeModel.Terraform;
    }
    if (type.equals(Constants.HCL_VARIABLE_IDENTIFIER)) {
      Variable variable = new Variable(block);
      return variable.getCombinedType();
    }
    if (type.equals(Constants.HCL_OUTPUT_IDENTIFIER)) {
      HCLObject outputObject = block.getObject();
      HCLProperty valueProperty = outputObject != null ? outputObject.findProperty("value") : null;
      HCLExpression value = valueProperty != null ? valueProperty.getValue() : null;
      if (value == null) return Types.Any;
      return ExtensionsKt.getType(value);
    }

    return rootBlock;
  }

  private static HclType wrapIfCountForEach(BlockType type, HCLBlock block) {
    HCLObject obj = block.getObject();
    if (obj == null) return type;
    if (obj.findProperty("count") != null) {
      return new ListType(type);
    }
    else if (obj.findProperty("for_each") != null) {
      return new MapType(type);
    }
    return type;
  }

  public static Map<String, PropertyOrBlockType> traverseParentBlockProperties(HCLBlock block, String type) {
    // TODO: Speedup, remove recursive up-traverse
    if (!(block.getParent() instanceof HCLObject bp)) return Map.of();
    if (!(bp.getParent() instanceof HCLBlock bpp)) return Map.of();
    Map<String, PropertyOrBlockType> properties = getBlockProperties(bpp);
    return properties.get(type) instanceof BlockType candidate ? candidate.getProperties() : Map.of();
  }

  public static Map<String, PropertyOrBlockType> getProviderProperties(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 1);
    ProviderType providerType = type != null && !type.isBlank() ? TypeModelProvider.getModel(block).getProviderType(type, block) : null;
    return HclTypeModelKt.withDefaults(providerType, TfTypeModel.AbstractProvider);
  }

  private static Map<String, PropertyOrBlockType> getProvisionerProperties(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 1);
    ProvisionerType provisionerType = type != null && !type.isBlank() ? TypeModelProvider.getModel(block).getProvisionerType(type) : null;
    return HclTypeModelKt.withDefaults(provisionerType, TfTypeModel.AbstractResourceProvisioner);
  }

  private static Map<String, PropertyOrBlockType> getBackendProperties(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 1);
    BackendType backendType = type != null && !type.isBlank() ? TypeModelProvider.getModel(block).getBackendType(type) : null;
    return HclTypeModelKt.withDefaults(backendType, TfTypeModel.AbstractBackend);
  }

  private static Map<String, PropertyOrBlockType> getConnectionProperties(HCLBlock block) {
    HCLObject obj = block.getObject();
    HCLProperty typeProperty = obj != null ? obj.findProperty("type") : null;
    HCLExpression type = typeProperty != null ? typeProperty.getValue() : null;
    Map<String, PropertyOrBlockType> properties = new HashMap<>(TfTypeModel.Connection.getProperties());
    if (type instanceof HCLStringLiteral literal) {
      switch (literal.getValue().toLowerCase(Locale.getDefault()).trim()) {
        case "ssh" -> properties.putAll(TfTypeModel.ConnectionPropertiesSSH);
        case "winrm" -> properties.putAll(TfTypeModel.ConnectionPropertiesWinRM);
        // TODO: Support interpolation resolving
        default -> LOG.warn("Unsupported 'connection' block type '" + literal.getValue() + "'");
      }
    }
    if (type == null) {
      // ssh by default
      properties.putAll(TfTypeModel.ConnectionPropertiesSSH);
    }
    return properties;
  }

  public static Map<String, PropertyOrBlockType> getResourceProperties(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 1);
    ResourceType resourceType = type != null && !type.isBlank() ? TypeModelProvider.getModel(block).getResourceType(type, block) : null;
    return HclTypeModelKt.withDefaults(resourceType, TfTypeModel.AbstractResource);
  }

  private static Map<String, PropertyOrBlockType> getDataSourceProperties(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 1);
    DataSourceType dataSourceType = type != null && !type.isBlank() ? TypeModelProvider.getModel(block).getDataSourceType(type, block) : null;
    return HclTypeModelKt.withDefaults(dataSourceType, TfTypeModel.AbstractDataSource);
  }

  private static Map<String, PropertyOrBlockType> getEphemeralProperties(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 1);
    EphemeralType ephemeralType = type != null && !type.isBlank() ? TypeModelProvider.getModel(block).getEphemeralType(type) : null;
    return HclTypeModelKt.withDefaults(ephemeralType, TfTypeModel.AbstractEphemeralResource);
  }

  private static Map<String, PropertyOrBlockType> getActionConfigProperties(HCLBlock configBlock) {
    HCLBlock actionBlock = PsiTreeUtil.getParentOfType(configBlock, HCLBlock.class);
    String type = actionBlock != null ? UtilKt.getNameElementUnquoted(actionBlock, 1) : null;
    ActionType actionType = type != null && !type.isBlank() ? TypeModelProvider.getModel(configBlock).getActionType(type, configBlock) : null;
    return actionType != null ? actionType.getConfigs() : Map.of();
  }

  @RequiredReadAction
  public static List<BlockType> getAllTypesForBlockByIdentifier(SmartPsiElementPointer<HCLBlock> blockPointer) {
    HCLBlock block = blockPointer.getElement();
    if (block == null) return List.of();
    String typeString = UtilKt.getNameElementUnquoted(block, 0);
    if (typeString == null) return List.of();
    String identifier = UtilKt.getNameElementUnquoted(block, 1);
    if (identifier == null) return List.of();
    TfTypeModel model = TypeModelProvider.getModel(block);
    return switch (typeString) {
      case Constants.HCL_RESOURCE_IDENTIFIER ->
        model.allResources().stream().filter(it -> Objects.equals(it.getType(), identifier)).collect(Collectors.toList());
      case Constants.HCL_DATASOURCE_IDENTIFIER ->
        model.allDataSources().stream().filter(it -> Objects.equals(it.getType(), identifier)).collect(Collectors.toList());
      case Constants.HCL_PROVIDER_IDENTIFIER ->
        model.allProviders().stream().filter(it -> Objects.equals(it.getType(), identifier)).collect(Collectors.toList());
      case Constants.HCL_EPHEMERAL_IDENTIFIER ->
        model.allEphemeralResources().stream().filter(it -> Objects.equals(it.getType(), identifier)).collect(Collectors.toList());
      default -> List.of();
    };
  }

  private static Map<String, PropertyOrBlockType> getModuleProperties(HCLBlock block) {
    Map<String, PropertyOrBlockType> defaults = TfTypeModel.Module.getProperties();
    Map<String, PropertyType> variables = getModuleRequiredVariables(block);
    if (variables.isEmpty()) return defaults;

    Map<String, PropertyOrBlockType> result = new LinkedHashMap<>(defaults);
    result.putAll(variables);
    return result;
  }

  public static Map<String, PropertyType> getModuleRequiredVariables(HCLBlock block) {
    Module module = Module.getAsModuleBlock(block);
    if (module == null) return Map.of();
    List<Variable> variables = module.getAllVariables();
    if (variables.isEmpty()) return Map.of();

    Map<String, PropertyType> result = new LinkedHashMap<>();
    for (Variable variable : variables) {
      boolean hasDefault = variable.getDefault() != null;
      HclType variableType = variable.getType();
      result.put(variable.getName(), new PropertyType(variable.getName(), variableType != null ? variableType : Types.Any,
                                                      null, true, null, null, true, !hasDefault, false, false, null, null, false));
    }
    return result;
  }

}
