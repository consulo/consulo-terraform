// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled("no RunManager headless (run configurations live in the execution implementation, not in consulo-it)")
public class TfRunConfigurationTest extends TfBaseRunConfigurationTest {
  @Test
  public void testMigratingRunConfigFrom242() {
  }

  @Test
  public void testGlobalOptionsEditor() {
  }
}
