// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.test;

public final class TfTestConstantsKt {
  private TfTestConstantsKt() {
  }

  public static final String TF_TEST_EXTENSION = "tftest.hcl";
  public static final String TF_MOCK_EXTENSION = "tfmock.hcl";

  public static final String HCL_TEST_IDENTIFIER = "test";
  public static final String HCL_RUN_IDENTIFIER = "run";
  public static final String HCL_VARIABLES_IDENTIFIER = "variables";
  public static final String HCL_PARALLEL_IDENTIFIER = "parallel";
  public static final String HCL_TARGET_IDENTIFIER = "target";

  public static final String HCL_MOCK_PROVIDER_IDENTIFIER = "mock_provider";
  public static final String HCL_MOCK_RESOURCE_IDENTIFIER = "mock_resource";
  public static final String HCL_MOCK_DATA_IDENTIFIER = "mock_data";

  public static final String HCL_OVERRIDE_RESOURCE_IDENTIFIER = "override_resource";
  public static final String HCL_OVERRIDE_DATA_IDENTIFIER = "override_data";
  public static final String HCL_OVERRIDE_MODULE_IDENTIFIER = "override_module";

  public static final String HCL_DEFAULTS_IDENTIFIER = "defaults";
}
