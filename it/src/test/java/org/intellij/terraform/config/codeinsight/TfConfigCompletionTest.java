// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.codeinsight;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled("consulo-it has no completion: CompletionService and the lookup live in consulo.ide.impl (not headless)")
public class TfConfigCompletionTest extends TfBaseCompletionTestCase {
  @Test
  public void testBlockKeywordCompletion() {
  }

  @Test
  public void testNoBlockKeywordCompletion() {
  }

  @Test
  public void testAllowedRootBlockInTerraform() {
  }

  @Test
  public void testResourceTypeCompletion() {
  }

  @Test
  public void testResourceQuotedTypeCompletion() {
  }

  @Test
  public void testResourceQuotedKeywordCompletion() {
  }

  @Test
  public void testResourceCommonPropertyCompletion() {
  }

  @Test
  public void testResourceDynamicCompletion() {
  }

  @Test
  public void testResourceForEachCompletion() {
  }

  @Test
  public void testResourceEachValueCompletion() {
  }

  @Test
  public void testResourceCommonPropertyCompletionFromModel() {
  }

  @Test
  public void testResourceCommonPropertyAlreadyDefinedNotShownAgain() {
  }

  @Test
  public void testResourceProviderCompletionFromModel() {
  }

  @Test
  public void testProviderCompletionWithAliases() {
  }

  @Test
  public void testResourcePropertyCompletionBeforeInnerBlock() {
  }

  @Test
  public void testResourceDependsOnCompletion() {
  }

  @Test
  public void testResourceTypeCompletionGivenDefinedProvidersOrForNoPropsProviders() {
  }

  @Test
  public void testResourceNonConfigurablePropertyIsNotAdvised() {
  }

  @Test
  public void testDataSourceTypeCompletion() {
  }

  @Test
  public void testCheckBlockCompletion() {
  }

  @Test
  public void testRemovedBlockCompletion() {
  }

  @Test
  public void testDataSourceQuotedTypeCompletion() {
  }

  @Test
  public void testDataSourceQuotedKeywordCompletion() {
  }

  @Test
  public void testDataSourceCommonPropertyCompletion() {
  }

  @Test
  public void testDataSourceCommonPropertyCompletionFromModel() {
  }

  @Test
  public void testDataSourceProviderCompletionFromModel() {
  }

  @Test
  public void testDataSourceDependsOnCompletion() {
  }

  @Test
  public void testDataSourceTypeCompletionGivenDefinedProviders() {
  }

  @Test
  public void testOutputBasicCompletion() {
  }

  @Test
  public void testVariableBasicCompletion() {
  }

  @Test
  public void testLifecycleBasicCompletion() {
  }

  @Test
  public void testOutputDependsOnCompletion() {
  }

  @Test
  public void testVariableTypeCompletion() {
  }

  @Test
  public void testSpecialHasDynamicAttributesPropertyNotAdvised() {
  }

  @Test
  public void testModuleProvidersPropertyCompletion() {
  }

  @Test
  public void testModuleProvidersBlockCompletion() {
  }

  @Test
  public void testModuleObjectVariableCompletion() {
  }

  @Test
  public void testModuleProvidersValueCompletion() {
  }

  @Test
  public void testModuleForEachCompletion() {
  }

  @Test
  public void testModuleDependsOnCompletion() {
  }

  @Test
  public void testImportBlockProperties() {
  }

  @Test
  public void testCompleteResourceFromAnotherModuleInImportBlock() {
  }

  @Test
  public void testCompleteResourceFromMovedBlock() {
  }

  @Test
  public void testOfficialResourcesVariants() {
  }

  @Test
  public void testAllResourcesVariants() {
  }

  @Test
  public void testTerraformBlockCompletion() {
  }

  @Test
  public void testTerraformBlockCompletionBackend() {
  }

  @Test
  public void testAllEphemeralResourcesCompletion() {
  }

  @Test
  public void testEphemeralPropertiesCompletion() {
  }

  @Test
  public void testEphemeralExpressionCompletion() {
  }

  @Test
  public void testAllActionCompletion() {
  }

  @Test
  public void testActionPropertiesCompletion() {
  }

  @Test
  public void testCompletionInActionTriggerBlock() {
  }

  @Test
  public void testRequiredProvidersCompletion() {
  }

  @Test
  public void testRequiredProvidersCompletionAfterProperty() {
  }

  @Test
  public void testSelfReferenceInPostCondition() {
  }

  @Test
  public void testNoCompletionsForEmptyDefaults() {
  }
}
