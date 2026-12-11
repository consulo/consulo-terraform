// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.codeinsight;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled("consulo-it has no completion: CompletionService and the lookup live in consulo.ide.impl (not headless)")
public class TfBackendCompletionTestCase extends TfBaseCompletionTestCase {
  @Test
  public void testTerraformBlockAdvised() {
  }

  @Test
  public void testBackendAllowedInTerraform() {
  }

  @Test
  public void testPropertiesInBackend() {
  }

  @Test
  public void testImportBlockCompletion() {
  }

  @Test
  public void testImportToCompletion() {
  }
}
