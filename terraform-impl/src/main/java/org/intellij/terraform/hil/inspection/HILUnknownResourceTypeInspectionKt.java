// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.inspection;

import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hil.psi.ILVariable;

public final class HILUnknownResourceTypeInspectionKt {
  private HILUnknownResourceTypeInspectionKt() {
  }

  public static boolean isExistingResourceType(ILVariable element, HCLElement host) {
    String name = element.getName();
    Module module = ExtensionsKt.getTerraformModule(host);
    return !module.getDefinedResources(name, null).isEmpty();
  }
}
