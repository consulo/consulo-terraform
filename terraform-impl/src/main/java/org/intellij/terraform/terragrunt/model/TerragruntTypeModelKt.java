// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.terragrunt.model;

import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.Hint;
import org.intellij.terraform.config.model.ListType;
import org.intellij.terraform.config.model.MapType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.SimpleValueHint;
import org.intellij.terraform.config.model.TfTypeModelKt;
import org.intellij.terraform.config.model.Types;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.intellij.terraform.terragrunt.TerragruntConstantsKt.*;

public final class TerragruntTypeModelKt {
  private TerragruntTypeModelKt() {
  }

  // BlockType(literal, args, properties = ...)
  private static BlockType block(String literal, int args, Map<String, PropertyOrBlockType> properties) {
    return new BlockType(literal, args, null, null, true, false, false, null, null, null, properties);
  }

  // PropertyType(name, type, hint = ..., required = ...)
  private static PropertyType property(String name, HclType type, @Nullable Hint hint, boolean required) {
    return new PropertyType(name, type, hint, true, null, null, true, required, false, false, null, null, false);
  }

  private static Map<String, PropertyOrBlockType> toMap(List<PropertyOrBlockType> list) {
    return TfTypeModelKt.toMap(list);
  }

  // Terragrunt `terraform` block schema based on Terragrunt documentation
  // https://terragrunt.gruntwork.io/docs/reference/config-blocks-and-attributes/#terraform
  public static final BlockType TfBlockType = block(
    Constants.HCL_TERRAFORM_IDENTIFIER, 0,
    toMap(List.of(
      new PropertyType(Constants.HCL_SOURCE_IDENTIFIER, Types.String),
      new PropertyType("include_in_copy", new ListType(Types.String)),
      new PropertyType("exclude_from_copy", new ListType(Types.String)),
      //TODO: default value is "true"
      new PropertyType("copy_terraform_lock_file", Types.Boolean),

      // Extra arguments block: https://terragrunt.gruntwork.io/docs/features/extra-arguments
      block("extra_arguments", 1, toMap(List.of(
        property("arguments", new ListType(Types.String), null, true),
        property(TERRAGRUNT_COMMANDS, new ListType(Types.String), null, true),
        new PropertyType("env_vars", new MapType(Types.String)),
        new PropertyType("required_var_files", new ListType(Types.String)),
        new PropertyType("optional_var_files", new ListType(Types.String))
      ))),

      // Hook blocks: before_hook, after_hook and error_hook
      block("before_hook", 0, createHooksProperties()),
      block("after_hook", 0, createHooksProperties()),
      block("error_hook", 0, toMap(List.of(
        property("on_errors", new ListType(Types.String), null, true),
        property(TERRAGRUNT_EXECUTE, new ListType(Types.String), null, true),
        new PropertyType(TERRAGRUNT_COMMANDS, new ListType(Types.String))
      )))
    ))
  );

  // https://terragrunt.gruntwork.io/docs/reference/hcl/blocks/#remote_state
  public static final BlockType RemoteStateBlockType = block(
    TERRAGRUNT_REMOTE_STATE, 0,
    toMap(List.of(
      property(Constants.HCL_BACKEND_IDENTIFIER, Types.String, null, true),
      property(Constants.HCL_CONFIG_IDENTIFIER, Types.Object, null, true),
      new PropertyType("disable_init", Types.Boolean),
      new PropertyType("disable_dependency_optimization", Types.Boolean),
      new PropertyType(
        "generate", Types.Object
        // IJPL-211118 Support predefined properties for PropertyType
        // properties = listOf(
        //   PropertyType(HCL_PATH_IDENTIFIER, Types.String, required = true),
        //   createIfExistsProperty(isRequired = true, isOptional = false)
        // ).toMap()
      ),
      new PropertyType("encryption", Types.Object)
    ))
  );

  public static final BlockType IncludeBlockType = block(
    TERRAGRUNT_INCLUDE, 1,
    toMap(List.of(
      property(Constants.HCL_PATH_IDENTIFIER, Types.String, null, true),
      new PropertyType("expose", Types.Boolean),
      property("merge_strategy", Types.String, new SimpleValueHint("no_merge", "shallow", "deep"), false)
    ))
  );

  public static final BlockType LocalsBlockType = block(Constants.HCL_LOCALS_IDENTIFIER, 0, Map.of());

  // https://terragrunt.gruntwork.io/docs/reference/hcl/blocks/#dependency
  public static final BlockType DependencyBlockType = block(
    TERRAGRUNT_DEPENDENCY, 1,
    toMap(List.of(
      property("config_path", Types.String, null, true),
      // TODO: default value is "true"
      new PropertyType("enabled", Types.Boolean),
      new PropertyType("skip_outputs", Types.Boolean),
      new PropertyType("mock_outputs", Types.Object),
      new PropertyType("mock_outputs_allowed_terraform_commands", new ListType(Types.String)),
      property("mock_outputs_merge_strategy_with_state", Types.String, new SimpleValueHint("no_merge", "shallow", "deep_map_only"), false)
    ))
  );

  public static final BlockType DependenciesBlockType = block(
    TERRAGRUNT_DEPENDENCIES, 0,
    toMap(List.of(property("paths", new ListType(Types.String), null, true)))
  );

  public static final BlockType GenerateBlockType = block(
    TERRAGRUNT_GENERATE, 1,
    toMap(List.of(
      property(Constants.HCL_PATH_IDENTIFIER, Types.String, null, true),
      property("contents", Types.String, null, true),

      createIfExistsProperty(),
      //TODO: default value is "skip"
      property("if_disabled", Types.String, new SimpleValueHint("remove", "remove_terragrunt", "skip"), false),
      //TODO: default value is "#"
      property("comment_prefix", Types.String, new SimpleValueHint("#", "//"), false),
      //TODO: default value is "false"
      new PropertyType("disable_signature", Types.Boolean),
      new PropertyType("disable", Types.Boolean)
    ))
  );

  public static final BlockType EngineBlockType = block(
    TERRAGRUNT_ENGINE, 0,
    toMap(List.of(
      property(Constants.HCL_SOURCE_IDENTIFIER, Types.String, null, true),
      new PropertyType(Constants.HCL_VERSION_IDENTIFIER, Types.String),
      property("type", Types.String, new SimpleValueHint("rpc"), false),
      new PropertyType("meta", Types.Object)
    ))
  );

  public static final BlockType FeatureBlockType = block(
    TERRAGRUNT_FEATURE, 1,
    toMap(List.of(property(Constants.HCL_DEFAULT_IDENTIFIER, Types.String, null, true)))
  );

  public static final BlockType ExcludeBlockType = block(
    TERRAGRUNT_EXCLUDE, 0,
    toMap(List.of(
      new PropertyType("if", Types.Boolean),
      property("actions", new ListType(Types.String), new SimpleValueHint("plan", "apply", "all", "all_except_output"), false),
      new PropertyType("exclude_dependencies", Types.Boolean),
      new PropertyType("no_run", Types.Boolean)
    ))
  );

  public static final BlockType ErrorsBlockType = block(
    TERRAGRUNT_ERRORS, 0,
    toMap(List.of(
      block(
        "retry", 1,
        toMap(List.of(
          property("retryable_errors", new ListType(Types.String), null, true),
          new PropertyType("max_attempts", Types.Number),
          new PropertyType("sleep_interval_sec", Types.Number)
        ))
      ),
      block(
        "ignore", 1,
        toMap(List.of(
          property("ignorable_errors", new ListType(Types.String), null, true),
          new PropertyType("message", Types.String),
          new PropertyType("signals", Types.Object)
        ))
      )
    ))
  );

  private static final List<BlockType> TerragruntRootBlocks = List.of(
    TfBlockType,
    RemoteStateBlockType,
    IncludeBlockType,
    LocalsBlockType,
    DependencyBlockType,
    DependenciesBlockType,
    GenerateBlockType,
    EngineBlockType,
    FeatureBlockType,
    ExcludeBlockType,
    ErrorsBlockType
  );
  public static final Map<String, BlockType> TerragruntRootBlocksMap = associateByLiteral(TerragruntRootBlocks);

  public static final List<PropertyOrBlockType> TerragruntBlocksAndAttributes = concat(TerragruntRootBlocks, TerragruntAttributesKt.TerragruntAttributes);

  public static final BlockType UnitBlockType = block(TERRAGRUNT_UNIT, 1, createStacksProperties());
  public static final BlockType StackBlockType = block(Constants.HCL_STACK_IDENTIFIER, 1, createStacksProperties());

  public static final List<BlockType> StackRootBlocks = List.of(UnitBlockType, StackBlockType, LocalsBlockType);
  public static final Map<String, BlockType> StackRootBlocksMap = associateByLiteral(StackRootBlocks);

  private static Map<String, PropertyOrBlockType> createHooksProperties() {
    return toMap(List.of(
      property(TERRAGRUNT_COMMANDS, new ListType(Types.String), null, true),
      property(TERRAGRUNT_EXECUTE, new ListType(Types.String), null, true),
      new PropertyType("working_dir", Types.String),
      //TODO: default value is "false"
      new PropertyType("run_on_error", Types.Boolean),
      new PropertyType("suppress_stdout", Types.Boolean),
      new PropertyType("if", Types.Boolean)
    ));
  }

  private static PropertyType createIfExistsProperty() {
    return createIfExistsProperty(false);
  }

  private static PropertyType createIfExistsProperty(boolean isRequired) {
    return property(
      "if_exists", Types.String,
      new SimpleValueHint("overwrite", "overwrite_terragrunt", "skip", "error"),
      isRequired
    );
  }

  private static Map<String, PropertyOrBlockType> createStacksProperties() {
    return toMap(List.of(
      property(Constants.HCL_SOURCE_IDENTIFIER, Types.String, null, true),
      property(Constants.HCL_PATH_IDENTIFIER, Types.String, null, true),
      new PropertyType("values", Types.Object),
      new PropertyType("no_dot_terragrunt_stack", Types.Boolean),
      new PropertyType("no_validation", Types.Boolean)
    ));
  }

  private static Map<String, BlockType> associateByLiteral(List<BlockType> blocks) {
    Map<String, BlockType> result = new LinkedHashMap<>();
    for (BlockType block : blocks) {
      result.put(block.getLiteral(), block);
    }
    return result;
  }

  private static List<PropertyOrBlockType> concat(List<? extends PropertyOrBlockType> a, List<? extends PropertyOrBlockType> b) {
    List<PropertyOrBlockType> result = new ArrayList<>(a.size() + b.size());
    result.addAll(a);
    result.addAll(b);
    return List.copyOf(result);
  }
}
