// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

public interface TfToolSettings {
  String getToolPath();

  void setToolPath(String toolPath);
}
