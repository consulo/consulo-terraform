// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import java.util.Set;

public final class Constants {
  public static final String HAS_DYNAMIC_ATTRIBUTES = "__has_dynamic_attributes";
  public static final String TIMEOUTS = "__timeouts__";

  public static final String HCL_RESOURCE_IDENTIFIER = "resource";
  public static final String HCL_DATASOURCE_IDENTIFIER = "data";
  public static final String HCL_PROVIDER_IDENTIFIER = "provider";
  public static final String HCL_MODULE_IDENTIFIER = "module";
  public static final String HCL_VARIABLE_IDENTIFIER = "variable";
  public static final String HCL_OUTPUT_IDENTIFIER = "output";
  public static final String HCL_TERRAFORM_IDENTIFIER = "terraform";
  public static final String HCL_TERRAFORM_REQUIRED_PROVIDERS = "required_providers";
  public static final String HCL_CONFIGURATION_ALIASES = "configuration_aliases";
  public static final String HCL_LOCALS_IDENTIFIER = "locals";
  public static final String HCL_PROVISIONER_IDENTIFIER = "provisioner";
  public static final String HCL_BACKEND_IDENTIFIER = "backend";
  public static final String HCL_LIFECYCLE_IDENTIFIER = "lifecycle";
  public static final String HCL_CONNECTION_IDENTIFIER = "connection";
  public static final String HCL_ACTION_IDENTIFIER = "action";
  public static final String HCL_MOVED_BLOCK_IDENTIFIER = "moved";
  public static final String HCL_DYNAMIC_BLOCK_IDENTIFIER = "dynamic";
  public static final String HCL_DYNAMIC_BLOCK_CONTENT_IDENTIFIER = "content";
  public static final String HCL_CLOUD_IDENTIFIER = "cloud";
  public static final String HCL_IMPORT_IDENTIFIER = "import";
  public static final String HCL_ATLAS_IDENTIFIER = "atlas";
  public static final String HCL_VALIDATION_IDENTIFIER = "validation";
  public static final String HCL_REMOVED_BLOCK_IDENTIFIER = "removed";
  public static final String HCL_CHECK_BLOCK_IDENTIFIER = "check";
  public static final String HCL_ASSERT_BLOCK_IDENTIFIER = "assert";
  public static final String HCL_WORKSPACES_BLOCK_IDENTIFIER = "workspaces";
  public static final String HCL_PRECONDITION_BLOCK_IDENTIFIER = "precondition";
  public static final String HCL_POSTCONDITION_BLOCK_IDENTIFIER = "postcondition";
  public static final String HCL_EPHEMERAL_IDENTIFIER = "ephemeral";
  public static final String HCL_SELF_IDENTIFIER = "self";
  public static final String HCL_PATH_IDENTIFIER = "path";
  public static final String HCL_LOCAL_IDENTIFIER = "local";
  public static final String HCL_VAR_IDENTIFIER = "var";
  public static final String HCL_DEPENDS_ON_IDENTIFIER = "depends_on";
  public static final String HCL_FOR_EACH_IDENTIFIER = "for_each";
  public static final String HCL_COUNT_IDENTIFIER = "count";
  public static final String HCL_SOURCE_IDENTIFIER = "source";
  public static final String HCL_VERSION_IDENTIFIER = "version";
  public static final String HCL_DEFAULT_IDENTIFIER = "default";
  public static final String HCL_INPUTS_IDENTIFIER = "inputs";
  public static final String HCL_TYPE_IDENTIFIER = "type";
  public static final String HCL_CONFIG_IDENTIFIER = "config";
  public static final String HCL_CONDITION_IDENTIFIER = "condition";
  public static final String HCL_ERROR_MESSAGE_IDENTIFIER = "error_message";
  public static final String HCL_ID_IDENTIFIER = "id";
  public static final String HCL_STACK_IDENTIFIER = "stack";
  public static final String HCL_COMPONENT_IDENTIFIER = "component";
  public static final String HCL_PROVIDERS_IDENTIFIER = "providers";
  public static final String HCL_CONST_IDENTIFIER = "const";
  public static final String HCL_SENSITIVE_IDENTIFIER = "sensitive";

  public static final String REGISTRY_DOMAIN = "registry.terraform.io";
  public static final String LATEST_VERSION = "latest";

  public static final String TF_FMT = "Terraform/OpenTofu format";

  public static final Set<String> OfficialProvidersNamespace = Set.of("hashicorp", "builtin");

  private Constants() {
  }
}
