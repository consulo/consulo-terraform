// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled("no RunManager and no action presentations headless (the line marker actions create run configurations)")
public class TfRunLineMarkerContributorTest extends TfBaseRunConfigurationTest {
  @Test
  public void testSimpleLineMarker() {
  }

  @Test
  public void testLineMarkerWithComment() {
  }

  @Test
  public void testLineMarkerWithWholeCommented() {
  }

  @Test
  public void testNotDuplicatedRunConfig() {
  }
}
