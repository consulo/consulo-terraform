// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.model;

import consulo.localize.LocalizeValue;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.terraform.localize.TftplLocalize;
import consulo.ui.image.Image;

import java.util.function.Supplier;

public enum TftplVariableType {
  LOOP_VARIABLE(TftplLocalize::tftplLoopVariableTitle, PlatformIconGroup::actionsRefresh),
  EXTERNAL_VARIABLE(TftplLocalize::tftplExternalVariableTitle, PlatformIconGroup::filetypesConfig);

  private final Supplier<LocalizeValue> presentableName;
  private final Supplier<? extends Image> icon;

  TftplVariableType(Supplier<LocalizeValue> presentableName, Supplier<? extends Image> icon) {
    this.presentableName = presentableName;
    this.icon = icon;
  }

  public String getPresentableName() {
    return presentableName.get().get();
  }

  public Image getIcon() {
    return icon.get();
  }
}
