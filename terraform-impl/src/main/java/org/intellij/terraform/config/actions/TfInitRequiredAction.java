// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.annotation.component.ActionImpl;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.terraform.localize.HCLLocalize;

@ActionImpl(id = "TfInitRequiredAction")
public class TfInitRequiredAction extends TfInitAction {
  public TfInitRequiredAction() {
    super(HCLLocalize.actionTfinitrequiredactionText(), HCLLocalize.actionTfinitrequiredactionDescription(),
          PlatformIconGroup.generalWarning(), false);
  }
}
