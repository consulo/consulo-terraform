// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.terragrunt;

import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.it.hil.HilItTestUtil;
import org.intellij.terraform.terragrunt.inspection.TerragruntDuplicatedBlocksInspection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.intellij.terraform.terragrunt.TerragruntFileTypeKt.TERRAGRUNT_MAIN_FILE;

@ExtendWith(HeadlessProjectExtension.class)
public class TerragruntInspectionTest {
  @Test
  public void testDuplicateTerragruntBlocks(CodeInsightTestFixture fixture) throws Exception {
    HilItTestUtil.enableInspections(fixture, TerragruntDuplicatedBlocksInspection.class);
    String errorMessage = HCLLocalize.terragruntDuplicatedBlocksInspectionErrorMessage("root").get();
    fixture.configureByText(TERRAGRUNT_MAIN_FILE, """
      <warning descr="%1$s">include "root" {
        path = find_in_parent_folders("root.hcl")
      }</warning>

      <warning descr="%1$s">include "root" {
        path = "${get_terragrunt_dir()}/../../_env/app.hcl"
      }</warning>""".formatted(errorMessage));
    HilItTestUtil.checkHighlighting(fixture, true, false, true);
  }
}
