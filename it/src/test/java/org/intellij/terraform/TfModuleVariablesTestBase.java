// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform;

import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import org.intellij.terraform.config.inspection.HclBlockMissingPropertyInspection;
import org.intellij.terraform.config.inspection.TfDuplicatedVariableInspection;
import org.intellij.terraform.config.inspection.TfVARSIncorrectElementInspection;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.config.model.local.TfLocalSchemaService;
import org.intellij.terraform.it.TfItTestUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Map;

/**
 * The test data is copied into the source root ({@code src/}).
 */
@ExtendWith(HeadlessProjectExtension.class)
public abstract class TfModuleVariablesTestBase {
  private final String myTestDataRoot;
  protected Map<String, String> myFiles;

  protected TfModuleVariablesTestBase(String testDataRoot) {
    myTestDataRoot = testDataRoot;
  }

  protected void setUp(CodeInsightTestFixture fixture) throws Exception {
    TypeModelProvider.getGlobalModel(); // ensure loaded, to avoid falling on the timeout
    TfItTestUtil.enableInspections(fixture,
                                   TfVARSIncorrectElementInspection.class,
                                   TfDuplicatedVariableInspection.class,
                                   HclBlockMissingPropertyInspection.class);
    myFiles = TfItTestUtil.copyDirectoryToProject(fixture, myTestDataRoot, "src");
    fixture.getProject().getInstance(TfLocalSchemaService.class).awaitModelsReady();
  }

  protected void testHighlighting(CodeInsightTestFixture fixture, String path) throws Exception {
    TfItTestUtil.testHighlighting(fixture, "src/" + path, myFiles.get("src/" + path));
  }

  @Test
  public void testMissingVariables(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    testHighlighting(fixture, "main.tf");
  }

  @Test
  public void testMainVariables(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    testHighlighting(fixture, "variables.tf");
  }

  @Test
  public void testDuplicateInModule(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    testHighlighting(fixture, "modules/fake_module/variables.tf");
  }
}
