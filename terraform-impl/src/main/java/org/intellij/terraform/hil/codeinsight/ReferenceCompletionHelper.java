// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.codeinsight;

import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.hcl.navigation.HCLQualifiedNameProvider;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class ReferenceCompletionHelper {
  private ReferenceCompletionHelper() {
  }

  /**
   * @return null or List<HCLProperty or HCLBlock>
   */
  public static @Nullable List<Object> findByFQNRef(String fqn, Module module) {
    List<String> parts = Arrays.asList(fqn.split("\\.", -1));
    if (parts.size() < 2) return null;
    String root = parts.get(0);
    if (parts.get(1).startsWith("#")) {
      // Specials
      // TODO: Support
      return null;
    }
    List<HCLBlock> second;
    switch (root) {
      case "resource" -> {
        List<Object> result = new ArrayList<>();
        String rest = String.join(".", parts.subList(2, parts.size()));
        for (HCLBlock it : module.getDefinedResources(parts.get(1), null)) {
          result.add(parts.get(1) + "." + it.getName() + "." + rest);
        }
        return result;
      }
      case "data" -> {
        List<Object> result = new ArrayList<>();
        String rest = String.join(".", parts.subList(2, parts.size()));
        for (HCLBlock it : module.getDefinedDataSources(parts.get(1), null)) {
          result.add("data." + parts.get(1) + "." + it.getName() + "." + rest);
        }
        return result;
      }
      case "provider" -> {
        // TODO: Check it would found any providers given type with other aliases
        second = module.findProviders(parts.get(1));
      }
      default -> {
        return null;
      }
    }
    if (parts.size() == 2) return new ArrayList<>(second);
    List<Object> result = new ArrayList<>();
    for (HCLBlock it : second) {
      Object found = find(it, parts.subList(2, parts.size()), fqn);
      if (found != null) result.add(found);
    }
    return result;
  }

  /**
   * @return either HCLProperty or HCLBlock or null
   */
  private static @Nullable Object find(HCLBlock block, List<String> parts, String fqn) {
    if (parts.isEmpty()) return null;
    HCLObject obj = block.getObject();
    if (obj == null) return null;
    HCLProperty property = obj.findProperty(parts.get(0));
    if (property != null) {
      return parts.size() == 1 ? property : null;
    }
    // TODO: Support many blocks with same name
    HCLBlock blk = null;
    for (HCLBlock it : obj.getBlockList()) {
      String name = HCLQualifiedNameProvider.getQualifiedModelName(it);
      if (name != null && (name.equals(fqn) || fqn.startsWith(name + "."))) {
        blk = it;
        break;
      }
    }
    if (blk != null) {
      return parts.size() == 1 ? blk : find(blk, parts.subList(1, parts.size()), fqn);
    }
    return null;
  }
}
