// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled("consulo-it has no completion: CompletionService and the lookup live in consulo.ide.impl (not headless)")
public class HILCompletionTest {
  @Test
  public void testMethodCompletion_BeginOnInterpolation() {
  }

  @Test
  public void testMethodCompletion_AsParameter() {
  }

  @Test
  public void testNoMethodCompletion_InSelect() {
  }

  @Test
  public void testSimpleVariableNoCompletion() {
  }

  @Test
  public void testSimpleVariableCompletion() {
  }

  @Test
  public void testSimpleVariableDefaultCompletion() {
  }

  @Test
  public void testSimpleVariableCompletionXY() {
  }

  @Test
  public void testSimpleVariableCompletionConcat() {
  }

  @Test
  public void testMappingVariableCompletion() {
  }

  @Test
  public void testMappingVariableUsingTypeCompletion() {
  }

  @Test
  public void testMappingVariableUsingTypeCompletionTuple() {
  }

  @Test
  public void testSelfReferenceCompletion() {
  }

  @Test
  public void testSelfReferenceCompletionAwsProvisioner() {
  }

  @Test
  public void testSelfReferenceCompletionAbracadabra() {
  }

  @Test
  public void testResourceNoForEachCompletion() {
  }

  @Test
  public void testResourceForEachCompletion() {
  }

  @Test
  public void testResourceForEachCompletionEachValues() {
  }

  @Test
  public void testPathCompletion() {
  }

  @Test
  public void testCountCompletionAfterCount() {
  }

  @Test
  public void testCountCompletion() {
  }

  @Test
  public void testCountCompletionPlusOne() {
  }

  @Test
  public void testCountCompletionDataAfterCount() {
  }

  @Test
  public void testCountCompletionData() {
  }

  @Test
  public void testCountCompletionDataPlusOne() {
  }

  @Test
  public void testModuleScopeCompletion() {
  }

  @Test
  public void testModuleNameCompletion() {
  }

  @Test
  public void testModuleInputNotCompleted() {
  }

  @Test
  public void testResourceTypeCompletion() {
  }

  @Test
  public void testResourceNameCompletion() {
  }

  @Test
  public void testResourceNameCompletionConcat() {
  }

  @Test
  public void testResourceNameCompletionData() {
  }

  @Test
  public void testResourcePropertyCompletion() {
  }

  @Test
  public void testResourcePropertyCompletionAfterNumber() {
  }

  @Test
  public void testResourcePropertyCompletionAfterStar() {
  }

  @Test
  public void testResourcePropertyCompletionAfterQuotedStar() {
  }

  @Test
  public void testResourcePropertyCompletionQuotedResourceName() {
  }

  @Test
  public void testDataSourceTypeCompletion() {
  }

  @Test
  public void testDataSourceNameCompletion() {
  }

  @Test
  public void testDataSourceNameCompletionConcat() {
  }

  @Test
  public void testDataSourceNameCompletionResource() {
  }

  @Test
  public void testDataSourcePropertyCompletion() {
  }

  @Test
  public void testDataSourcePropertyCompletionAfterNumber() {
  }

  @Test
  public void testDataSourcePropertyCompletionAfterSelect() {
  }

  @Test
  public void testDataSourcePropertyCompletionAfterStar() {
  }

  @Test
  public void testDataSourcePropertyCompletionAfterQuotedStar() {
  }

  @Test
  public void testDataSourcePropertyCompletionQuotedDataSourceName() {
  }

  @Test
  public void testSpecial_HasDynamicAttributes_Property_Not_Advised() {
  }

  @Test
  public void testLocalCompletion() {
  }

  @Test
  public void testLocalCompletionAfter() {
  }

  @Test
  public void testLocalsCompletion() {
  }

  @Test
  public void testLocals2Completion() {
  }

  @Test
  public void testDefinedComputedBlockCompletion() {
  }

  @Test
  public void testDefinedFunctionsCompletion() {
  }
}
