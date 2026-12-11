// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import java.util.List;

// Model for element types

public interface HclType {
  String getPresentableText();

  default List<String> getSuggestedValues() {
    return List.of();
  }
}
