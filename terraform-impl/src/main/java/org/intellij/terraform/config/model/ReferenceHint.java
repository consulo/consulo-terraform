// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

// TODO: Use some 'Reference' class
public class ReferenceHint implements Hint {
  private final String[] hint;

  public ReferenceHint(String... hint) {
    this.hint = hint;
  }

  public String[] getHint() {
    return hint;
  }
}
