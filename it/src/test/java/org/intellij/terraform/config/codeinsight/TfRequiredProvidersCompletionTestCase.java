// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.codeinsight;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled("consulo-it has no completion: CompletionService and the lookup live in consulo.ide.impl (not headless)")
public class TfRequiredProvidersCompletionTestCase {
  @Test
  public void testTerraformBlockCompletionRequiredProvidersEnabled() {
  }

  @Test
  public void testTerraformBlockCompletionRequiredProvidersDisabled() {
  }

  @Test
  public void testTofuBlockCompletionRequiredProvidersEnabled() {
  }

  @Test
  public void testTofuBlockCompletionRequiredProvidersDisabled() {
  }
}
