// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.version;

public class MalformedConstraintException extends Exception {
  public MalformedConstraintException(String message) {
    super(message);
  }
}
