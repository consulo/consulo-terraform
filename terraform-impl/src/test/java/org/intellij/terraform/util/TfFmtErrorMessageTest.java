// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.util;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Tests {@code normalizeAnsiText} of the asynchronous {@code terraform fmt} formatting service.
 */
@Disabled("TfAsyncFormattingService (terraform fmt on reformat) and its normalizeAnsiText are not ported: no asynchronous formatting service API")
public class TfFmtErrorMessageTest {
  @Test
  public void testResourceErrorMessage() {
  }

  @Test
  public void testTfBlockErrorMessage() {
  }
}
