// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.terragrunt.model;

import org.intellij.terraform.config.model.Argument;
import org.intellij.terraform.config.model.ListType;
import org.intellij.terraform.config.model.TfFunction;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.config.model.VariadicArgument;

import java.util.List;

public final class TerragruntFunctionsKt {
  private TerragruntFunctionsKt() {
  }

  // Terragrunt built-in helper functions
  // Source: https://terragrunt.gruntwork.io/docs/reference/hcl/functions
  public static final List<TfFunction> TerragruntFunctions = List.of(
    new TfFunction(
      "find_in_parent_folders", Types.String,
      new Argument[]{
        new Argument(Types.String, "filename"),
        new VariadicArgument(Types.String, "fallback")
      }
    ),
    new TfFunction("path_relative_to_include", Types.String),
    new TfFunction("path_relative_from_include", Types.String),
    new TfFunction(
      "get_env", Types.String,
      new Argument[]{
        new Argument(Types.String, "NAME"),
        new VariadicArgument(Types.String, "DEFAULT")
      }
    ),
    new TfFunction("get_platform", Types.String),
    new TfFunction("get_repo_root", Types.String),
    new TfFunction("get_path_from_repo_root", Types.String),
    new TfFunction("get_path_to_repo_root", Types.String),
    new TfFunction("get_terragrunt_dir", Types.String),
    new TfFunction("get_parent_terragrunt_dir", Types.String),
    new TfFunction("get_original_terragrunt_di", Types.String),
    new TfFunction("get_terraform_commands_that_need_vars", new ListType(Types.String)),
    new TfFunction("get_terraform_commands_that_need_input", new ListType(Types.String)),
    new TfFunction("get_terraform_commands_that_need_locking", new ListType(Types.String)),
    new TfFunction("get_terraform_commands_that_need_parallelism", new ListType(Types.String)),
    new TfFunction("get_aws_account_alias", Types.String),
    new TfFunction("get_aws_account_id", Types.String),
    new TfFunction("get_aws_caller_identity_arn", Types.String),
    new TfFunction("get_terraform_command", Types.String),
    new TfFunction("get_terraform_cli_args", new ListType(Types.String)),
    new TfFunction("get_default_retryable_errors", new ListType(Types.String)),
    new TfFunction("get_aws_caller_identity_user_id", Types.String),
    new TfFunction(
      "run_cmd", Types.String,
      new Argument[]{
        new Argument(Types.String, "command"),
        new VariadicArgument(Types.String, "arg"),
      }
    ),
    new TfFunction(
      "read_terragrunt_config", Types.Object,
      new Argument[]{new Argument(Types.String, "config_path")}
    ),
    new TfFunction(
      "sops_decrypt_file", Types.String,
      new Argument[]{new Argument(Types.String, "file_path")}
    ),
    new TfFunction("get_terragrunt_source_cli_flag", Types.String),
    new TfFunction(
      "read_tfvars_file", Types.Object,
      new Argument[]{new Argument(Types.String, "file_path")}
    ),

    new TfFunction(
      "mark_as_read", Types.String,
      new Argument[]{new Argument(Types.String, "file_path")}
    ),
    new TfFunction(
      "constraint_check", Types.Boolean,
      new Argument[]{
        new Argument(Types.String, "version"),
        new Argument(Types.String, "constraint")
      }
    )
  );
}
