// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.stack.deployment;

import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.ListType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.model.TfTypeModelKt;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.stack.component.TfComponentTypeModelKt;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TfDeployTypeModelKt {
  private TfDeployTypeModelKt() {
  }

  public static final String DEPLOYMENT_GROUP_BLOCK = "deployment_group";

  // BlockType(literal, args, required = ..., properties = ...)
  private static BlockType block(String literal, int args, boolean required, List<PropertyOrBlockType> properties) {
    return new BlockType(literal, args, null, null, true, required, false, null, null, null, TfTypeModelKt.toMap(properties));
  }

  // PropertyType(name, type, required = ..., conflictsWith = ...)
  private static PropertyType property(String name, HclType type, boolean required, @Nullable List<String> conflictsWith) {
    return new PropertyType(name, type, null, true, null, null, true, required, false, false, null, conflictsWith, false);
  }

  public static final BlockType DeploymentBlock = block(
    "deployment", 1, false,
    List.of(
      TfComponentTypeModelKt.InputsProperty,
      new PropertyType(DEPLOYMENT_GROUP_BLOCK, Types.String),
      new PropertyType("destroy", Types.Boolean),
      new PropertyType(Constants.HCL_IMPORT_IDENTIFIER, Types.Boolean)
    )
  );

  public static final BlockType DeploymentGroupBlock = block(
    DEPLOYMENT_GROUP_BLOCK, 1, false,
    List.of(
      property("auto_approve_checks", Types.Array, true, null)
    )
  );

  public static final BlockType DeploymentAutoApproveBlock = block(
    "deployment_auto_approve", 1, false,
    List.of(
      block(Constants.HCL_CHECK_BLOCK_IDENTIFIER, 0, true, List.of(
        property(Constants.HCL_CONDITION_IDENTIFIER, Types.Boolean, true, null),
        property("reason", Types.String, true, null)
      ))
    )
  );

  public static final BlockType IdentityTokenBlock = block(
    "identity_token", 1, false,
    List.of(
      property("audience", new ListType(Types.String), true, null)
    )
  );

  public static final BlockType StoreBlock = block(
    "store", 2, false,
    List.of(
      property("name", Types.String, true, List.of(Constants.HCL_ID_IDENTIFIER)),
      property(Constants.HCL_ID_IDENTIFIER, Types.String, false, List.of("name")),
      property("category", Types.String, true, null)
    )
  );

  public static final BlockType PublishOutputsBlock = block(
    "publish_outputs", 1, false,
    List.of(
      property("value", Types.Any, true, null),
      TfTypeModel.DescriptionProperty
    )
  );

  public static final BlockType UpstreamInput = block(
    "upstream_input", 1, false,
    List.of(
      property(Constants.HCL_TYPE_IDENTIFIER, Types.String, true, null),
      property(Constants.HCL_SOURCE_IDENTIFIER, Types.String, true, null)
    )
  );

  public static final List<BlockType> TfDeployRootBlocks = List.of(
    DeploymentBlock,
    DeploymentGroupBlock,
    DeploymentAutoApproveBlock,
    IdentityTokenBlock,
    StoreBlock,
    PublishOutputsBlock,
    UpstreamInput,
    TfTypeModel.Locals
  );

  public static final Map<String, BlockType> TfDeployRootBlocksMap = associateByLiteral(TfDeployRootBlocks);

  private static Map<String, BlockType> associateByLiteral(List<BlockType> blocks) {
    Map<String, BlockType> result = new LinkedHashMap<>();
    for (BlockType block : blocks) {
      result.put(block.getLiteral(), block);
    }
    return result;
  }
}
