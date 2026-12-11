// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import org.intellij.terraform.install.TfToolType;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * No RunManager headless: the run configurations created by a test are not removed after it (none are created by the
 * tests that run).
 */
@ExtendWith(HeadlessProjectExtension.class)
public abstract class TfBaseRunConfigurationTest {
  protected String getTestDataPath() {
    return "runtime";
  }

  protected void setUp(CodeInsightTestFixture fixture) {
    TfProjectSettings.getInstance(fixture.getProject()).setToolPath(TfToolType.TERRAFORM.getBinaryName());
  }
}
