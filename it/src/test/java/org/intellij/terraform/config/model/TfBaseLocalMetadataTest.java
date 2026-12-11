// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled(TfBaseLocalMetadataTest.REASON)
public abstract class TfBaseLocalMetadataTest {
  static final String REASON = "the local metadata is built by running the terraform CLI (providers schema -json): the original tests mock the command line service, which can't be replaced headless, and use trusted projects and the workspace model, which Consulo doesn't have";

  @Test
  public void testLocalMetadataLoaded() {
  }

  @Test
  public void testLocalMetadataUpdated() {
  }

  @Test
  public void testLocalMetadataWorksInTrustedProject() {
  }

  @Test
  public void testLocalMetadataRequiresTrust() {
  }

  @Test
  public void testLocalMetadataNotUpdatedIfForbidden() {
  }

  @Test
  public void testActionWorksEvenIfLoadingIsForbidden() {
  }

  @Test
  public void testPickUpOldMetaOnError() {
  }

  @Test
  public void testNotPumpOnError() {
  }
}
