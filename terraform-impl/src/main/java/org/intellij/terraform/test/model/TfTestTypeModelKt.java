// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.test.model;

import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.Hint;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.SimpleValueHint;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.model.TfTypeModelKt;
import org.intellij.terraform.config.model.Types;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.intellij.terraform.test.TfTestConstantsKt.*;

public final class TfTestTypeModelKt {
  private TfTestTypeModelKt() {
  }

  // BlockType(literal, args, properties = ...)
  private static BlockType block(String literal, int args, List<PropertyOrBlockType> properties) {
    return new BlockType(literal, args, null, null, true, false, false, null, null, null, TfTypeModelKt.toMap(properties));
  }

  // PropertyType(name, type, hint = ..., required = ...)
  private static PropertyType property(String name, HclType type, @Nullable Hint hint, boolean required) {
    return new PropertyType(name, type, hint, true, null, null, true, required, false, false, null, null, false);
  }

  private static final PropertyType ParallelProperty = new PropertyType(HCL_PARALLEL_IDENTIFIER, Types.Boolean);

  private static final BlockType TfTestBlock = block(HCL_TEST_IDENTIFIER, 0, List.of(ParallelProperty));

  private static final BlockType TfTestVariablesBlock = block(HCL_VARIABLES_IDENTIFIER, 0, List.of());

  private static final BlockType TfTestModuleBlock = block(
    Constants.HCL_MODULE_IDENTIFIER, 0,
    List.of(
      property(Constants.HCL_SOURCE_IDENTIFIER, Types.String, null, true),
      new PropertyType(Constants.HCL_VERSION_IDENTIFIER, Types.String)
    )
  );

  private static final BlockType TfTestPlanOptionsBlock = block(
    "plan_options", 0,
    List.of(
      property("mode", Types.Identifier, new SimpleValueHint("normal", "refresh-only"), false),
      new PropertyType("refresh", Types.Boolean),
      new PropertyType("replace", Types.Array),
      new PropertyType(HCL_TARGET_IDENTIFIER, Types.Array)
    )
  );

  private static final BlockType TfTestAssertBlock = block(
    Constants.HCL_ASSERT_BLOCK_IDENTIFIER, 0,
    List.of(
      property(Constants.HCL_CONDITION_IDENTIFIER, Types.Boolean, null, true),
      property(Constants.HCL_ERROR_MESSAGE_IDENTIFIER, Types.String, null, true)
    )
  );

  private static final SimpleValueHint ApplyPlanHints = new SimpleValueHint("apply", "plan");

  private static final BlockType TfTestRunBlock = block(
    HCL_RUN_IDENTIFIER,
    1,
    List.of(
      property("command", Types.Identifier, ApplyPlanHints, false),
      TfTestPlanOptionsBlock,
      TfTestVariablesBlock,
      TfTestModuleBlock,
      new PropertyType(Constants.HCL_PROVIDERS_IDENTIFIER, Types.Object),
      TfTestAssertBlock,
      new PropertyType("expect_failures", Types.Array),
      new PropertyType("state_key", Types.String),
      ParallelProperty
    )
  );

  private static final PropertyType TargetProperty = property(HCL_TARGET_IDENTIFIER, Types.Identifier, null, true);
  private static final PropertyType ValuesProperty = new PropertyType("values", Types.Object);

  private static final PropertyType OverrideDuringProperty = property(
    "override_during",
    Types.Identifier,
    new SimpleValueHint("apply", "plan"),
    false
  );

  private static final PropertyType DefaultsProperty = new PropertyType(HCL_DEFAULTS_IDENTIFIER, Types.Object);

  // Override blocks
  private static final BlockType TfOverrideResourceBlock = block(
    HCL_OVERRIDE_RESOURCE_IDENTIFIER, 0,
    List.of(TargetProperty, ValuesProperty, OverrideDuringProperty)
  );

  private static final BlockType TfOverrideDataBlock = block(
    HCL_OVERRIDE_DATA_IDENTIFIER, 0,
    List.of(TargetProperty, ValuesProperty, OverrideDuringProperty)
  );

  private static final BlockType TfOverrideModuleBlock = block(
    HCL_OVERRIDE_MODULE_IDENTIFIER, 0,
    List.of(TargetProperty, new PropertyType("outputs", Types.Object), OverrideDuringProperty)
  );

  // Mock blocks
  private static final BlockType TfMockResourceBlock = block(
    HCL_MOCK_RESOURCE_IDENTIFIER,
    1,
    List.of(DefaultsProperty, OverrideDuringProperty)
  );

  private static final BlockType TfMockDataBlock = block(
    HCL_MOCK_DATA_IDENTIFIER,
    1,
    List.of(DefaultsProperty, OverrideDuringProperty)
  );

  private static final BlockType TfMockProviderBlock = block(
    HCL_MOCK_PROVIDER_IDENTIFIER,
    1,
    List.of(
      new PropertyType("alias", Types.String),
      new PropertyType(Constants.HCL_SOURCE_IDENTIFIER, Types.String),
      OverrideDuringProperty,
      TfMockResourceBlock,
      TfMockDataBlock,
      TfOverrideResourceBlock,
      TfOverrideDataBlock
    )
  );

  public static final List<BlockType> TfTestRootBlocks = sortedByLiteral(List.of(
    TfTestBlock,
    TfTestRunBlock,
    TfTestVariablesBlock,
    TfTypeModel.AbstractProvider,
    // Mocks
    TfMockProviderBlock,
    TfMockResourceBlock,
    TfMockDataBlock,
    // Overrides
    TfOverrideResourceBlock,
    TfOverrideDataBlock,
    TfOverrideModuleBlock
  ));

  public static final Map<String, BlockType> TfTestRootBlocksMap = associateByLiteral(TfTestRootBlocks);

  public static final List<BlockType> TfMockRootBlocks = List.of(TfMockResourceBlock, TfMockDataBlock);
  public static final Map<String, BlockType> TfMockRootBlocksMap = associateByLiteral(TfMockRootBlocks);

  private static List<BlockType> sortedByLiteral(List<BlockType> blocks) {
    List<BlockType> result = new ArrayList<>(blocks);
    result.sort(Comparator.comparing(BlockType::getLiteral));
    return List.copyOf(result);
  }

  private static Map<String, BlockType> associateByLiteral(List<BlockType> blocks) {
    Map<String, BlockType> result = new LinkedHashMap<>();
    for (BlockType block : blocks) {
      result.put(block.getLiteral(), block);
    }
    return result;
  }
}
