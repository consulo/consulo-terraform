// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled(TfBaseLocalMetadataTest.REASON)
public class TfLazyLocalMetadataTest extends TfBaseLocalMetadataTest {
  @Test
  public void testNewLockNotPickedUpIfLazy() {
  }
}
