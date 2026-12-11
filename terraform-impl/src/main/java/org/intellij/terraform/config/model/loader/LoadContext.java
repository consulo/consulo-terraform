// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

public class LoadContext {
  private final TfReusePool pool;
  private final LoadingModel model;

  public LoadContext(TfReusePool pool, LoadingModel model) {
    this.pool = pool;
    this.model = model;
  }

  public TfReusePool getPool() {
    return pool;
  }

  public LoadingModel getModel() {
    return model;
  }
}
