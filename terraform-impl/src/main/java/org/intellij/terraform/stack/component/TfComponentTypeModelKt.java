// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.stack.component;

import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.model.TfTypeModelKt;
import org.intellij.terraform.config.model.Types;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TfComponentTypeModelKt {
  private TfComponentTypeModelKt() {
  }

  // BlockType(literal, args, properties = ...)
  private static BlockType block(String literal, int args, List<PropertyOrBlockType> properties) {
    return new BlockType(literal, args, null, null, true, false, false, null, null, null, TfTypeModelKt.toMap(properties));
  }

  // PropertyType(name, type, required = ...)
  private static PropertyType property(String name, HclType type, boolean required) {
    return new PropertyType(name, type, null, true, null, null, true, required, false, false, null, null, false);
  }

  private static final PropertyType SourceProperty = property(Constants.HCL_SOURCE_IDENTIFIER, Types.String, true);
  private static final PropertyType ProvidersProperty = property(Constants.HCL_PROVIDERS_IDENTIFIER, Types.Object, true);
  private static final PropertyType ForEachProperty = new PropertyType(Constants.HCL_FOR_EACH_IDENTIFIER, Types.Any);
  private static final PropertyType TypeProperty = property(Constants.HCL_TYPE_IDENTIFIER, Types.Any, true);

  public static final PropertyType InputsProperty = property(Constants.HCL_INPUTS_IDENTIFIER, Types.Object, true);

  public static final BlockType ComponentBlockType = block(
    Constants.HCL_COMPONENT_IDENTIFIER, 1,
    List.of(
      SourceProperty,
      createVersionProperty(),
      InputsProperty,
      ProvidersProperty,
      new PropertyType(Constants.HCL_DEPENDS_ON_IDENTIFIER, Types.Array),
      ForEachProperty
    )
  );

  public static final BlockType TfStackBlock = block(
    Constants.HCL_STACK_IDENTIFIER, 1,
    List.of(
      SourceProperty,
      createVersionProperty(true),
      InputsProperty
    )
  );

  public static final BlockType ComponentProvider = block(
    Constants.HCL_PROVIDER_IDENTIFIER, 2,
    List.of(
      block(Constants.HCL_CONFIG_IDENTIFIER, 0, List.of()),
      ForEachProperty
    )
  );

  public static final BlockType ComponentVariable = block(
    Constants.HCL_VARIABLE_IDENTIFIER, 1,
    List.of(
      TypeProperty,
      TfTypeModel.VariableDefault,
      TfTypeModel.DescriptionProperty,
      TfTypeModel.SensitiveProperty,
      TfTypeModel.NullableProperty,
      TfTypeModel.EphemeralProperty
    )
  );

  public static final BlockType ComponentOutput = block(
    Constants.HCL_OUTPUT_IDENTIFIER, 1,
    List.of(
      TypeProperty,
      TfTypeModel.ValueProperty,
      TfTypeModel.DescriptionProperty,
      TfTypeModel.SensitiveProperty,
      TfTypeModel.EphemeralProperty
    )
  );

  public static final BlockType RemovedComponent = block(
    Constants.HCL_REMOVED_BLOCK_IDENTIFIER, 0,
    List.of(
      SourceProperty,
      TfTypeModel.FromProperty,
      ProvidersProperty,
      ForEachProperty
    )
  );

  public static final List<BlockType> TfComponentRootBlocks = List.of(
    ComponentBlockType,
    TfStackBlock,
    TfTypeModel.RequiredProviders,
    ComponentProvider,
    ComponentVariable,
    ComponentOutput,
    RemovedComponent,
    TfTypeModel.Locals
  );

  public static final Map<String, BlockType> TfComponentRootBlocksMap = associateByLiteral(TfComponentRootBlocks);

  public static PropertyType createVersionProperty() {
    return createVersionProperty(false);
  }

  public static PropertyType createVersionProperty(boolean isRequired) {
    return property(Constants.HCL_VERSION_IDENTIFIER, Types.String, isRequired);
  }

  private static Map<String, BlockType> associateByLiteral(List<BlockType> blocks) {
    Map<String, BlockType> result = new LinkedHashMap<>();
    for (BlockType block : blocks) {
      result.put(block.getLiteral(), block);
    }
    return result;
  }
}
