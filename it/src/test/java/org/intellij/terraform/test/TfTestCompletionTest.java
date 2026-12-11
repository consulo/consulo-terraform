// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.test;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled("consulo-it has no completion: CompletionService and the lookup live in consulo.ide.impl (not headless)")
public class TfTestCompletionTest {
  @Test
  public void testRootBlocksCompletion() {
  }

  @Test
  public void testAllowedRootBlocksInTfTest() {
  }

  @Test
  public void testAllowedRootBlocksInTfMock() {
  }

  @Test
  public void testAutoInsertCompletion() {
  }

  @Test
  public void testRunBlockPropertiesCompletion() {
  }

  @Test
  public void testFunctionCompletionInTfTest() {
  }

  @Test
  public void testBlockTypeNameCompletion() {
  }

  @Test
  public void testProviderPropertiesCompletionInTfTest() {
  }

  @Test
  public void testDefaultsPropertiesCompletion() {
  }

  @Test
  public void testVariablesBlockPropertiesCompletion() {
  }

  @Test
  public void testVariablesCompletionBasedOnModuleSource() {
  }
}
