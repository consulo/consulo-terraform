// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import java.util.*;

public final class TfTypeModelKt {
  private TfTypeModelKt() {
  }

  public static Map<String, PropertyOrBlockType> toMap(Collection<? extends PropertyOrBlockType> receiver) {
    Map<String, List<PropertyOrBlockType>> grouped = new LinkedHashMap<>();
    for (PropertyOrBlockType type : receiver) {
      grouped.computeIfAbsent(type.getName(), k -> new ArrayList<>()).add(type);
    }
    Set<String> broken = new HashSet<>();
    for (Map.Entry<String, List<PropertyOrBlockType>> entry : grouped.entrySet()) {
      if (entry.getValue().size() > 1) broken.add(entry.getKey());
    }
    if (!broken.isEmpty()) {
      throw new IllegalStateException("Grouping clash on keys: " + broken);
    }
    Map<String, PropertyOrBlockType> result = new LinkedHashMap<>();
    for (PropertyOrBlockType type : receiver) {
      result.put(type.getName(), type);
    }
    return result;
  }
}
