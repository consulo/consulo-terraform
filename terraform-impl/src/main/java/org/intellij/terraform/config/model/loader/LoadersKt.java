// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

import com.google.gson.Gson;
import consulo.application.Application;

public final class LoadersKt {
  private LoadersKt() {
  }

  /**
   * The mapper for the Terraform metadata and schema JSON. It keeps the property order of the source
   * (Gson {@code JsonObject} preserves insertion order).
   */
  public static final Gson tfJsonMapper = new Gson();

  public static void warnOrFailInInternalMode(String message) {
    Application application = Application.get();
    if (application.isUnitTestMode() || application.isInternal()) {
      TfMetadataLoader.getLOG().error(message);
      assert false : message;
    }
    TfMetadataLoader.getLOG().warn(message);
  }
}
