// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.terragrunt.model;

import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.model.ListType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.Types;

import java.util.List;

public final class TerragruntAttributesKt {
  private TerragruntAttributesKt() {
  }

  // https://terragrunt.gruntwork.io/docs/reference/hcl/attributes/
  public static final List<PropertyType> TerragruntAttributes = List.of(
    new PropertyType(Constants.HCL_INPUTS_IDENTIFIER, Types.Object),
    new PropertyType("download_dir", Types.String),
    new PropertyType("prevent_destroy", Types.Boolean),
    new PropertyType("skip", Types.Boolean),
    new PropertyType("iam_role", Types.String),
    new PropertyType("iam_assume_role_duration", Types.Number),
    new PropertyType("iam_assume_role_session_name", Types.String),
    new PropertyType("iam_web_identity_token", Types.String),
    new PropertyType("terraform_binary", Types.String),
    new PropertyType("terraform_version_constraint", Types.String),
    new PropertyType("terragrunt_version_constraint", Types.String),
    new PropertyType("retryable_errors", new ListType(Types.String))
  );
}
