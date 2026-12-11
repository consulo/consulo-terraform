// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled("consulo-it has no completion: CompletionService and the lookup live in consulo.ide.impl (not headless); the providers are added by an insert handler of the completion")
public class TfAddRequiredProvidersBlockTest {
  @Test
  public void testAddProviderToEmptyFile() {
  }

  @Test
  public void testAddResourceToEmptyFile() {
  }

  @Test
  public void testAddProviderToEmptyTerraformBlock() {
  }

  @Test
  public void testAddProviderToExistingProvidersList() {
  }

  @Test
  public void testAddProviderForEphemeralBlock() {
  }

  @Test
  public void testAddProviderToAnotherFile() {
  }
}
