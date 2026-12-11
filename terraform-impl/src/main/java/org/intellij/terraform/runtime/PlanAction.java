// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.annotation.component.ActionImpl;

@ActionImpl(id = "TfPlanConfigAction")
public class PlanAction extends TfRunBaseConfigAction {
  @Override
  public TfCommand getCommand() {
    return TfCommand.PLAN;
  }
}
