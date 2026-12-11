// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.annotation.component.ActionImpl;
import consulo.annotation.component.ActionParentRef;
import consulo.annotation.component.ActionRef;
import consulo.annotation.component.ActionRefAnchor;
import consulo.terraform.icon.TerraformIconGroup;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.ex.action.IdeActions;
import org.intellij.terraform.install.TfToolType;

@ActionImpl(
  id = "TofuTools",
  children = {
    @ActionRef(type = TfInitAction.class),
    @ActionRef(type = TfFmtFileAction.class),
    @ActionRef(type = TfGenerateLocalMetadataAction.class)
  },
  parents = {
    @ActionParentRef(value = @ActionRef(id = IdeActions.ACTION_CODE_MENU), anchor = ActionRefAnchor.LAST),
    @ActionParentRef(value = @ActionRef(id = IdeActions.GROUP_PROJECT_VIEW_POPUP), anchor = ActionRefAnchor.LAST),
    @ActionParentRef(value = @ActionRef(id = IdeActions.GROUP_EDITOR_POPUP), anchor = ActionRefAnchor.LAST)
  }
)
public class TofuToolsActionGroup extends TfExternalToolsActionGroup {
  public TofuToolsActionGroup() {
    super(HCLLocalize.groupTofutoolsText(), HCLLocalize.groupTofutoolsDescription(), TerraformIconGroup.opentofu(), TfToolType.OPENTOFU);
  }
}
