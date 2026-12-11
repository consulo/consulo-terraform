// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.annotation.component.ActionImpl;
import consulo.annotation.component.ActionParentRef;
import consulo.annotation.component.ActionRef;
import consulo.application.dumb.DumbAware;
import consulo.fileTemplate.FileTemplate;
import consulo.ide.action.CreateFileFromTemplateAction;
import consulo.ide.action.CreateFileFromTemplateDialog;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.icon.TerraformIconGroup;
import consulo.terraform.localize.HCLLocalize;
import org.jspecify.annotations.Nullable;

// the "Deployment" new-file category (NewFileActionWithCategory) is not supported by the platform
@ActionImpl(id = "NewTerraformFile", parents = @ActionParentRef(@ActionRef(id = "NewGroup")))
public class TfCreateFileFromTemplateAction extends CreateFileFromTemplateAction implements DumbAware {
  public TfCreateFileFromTemplateAction() {
    super(HCLLocalize.actionNewterraformfileText(), LocalizeValue.empty(), TerraformIconGroup.terraform());
  }

  @Override
  protected void buildDialog(Project project, PsiDirectory directory, CreateFileFromTemplateDialog.Builder builder) {
    builder.setTitle(HCLLocalize.actionCreateTerraformFileTitle());

    for (TerraformTemplate template : TerraformTemplate.values()) {
      builder.addKind(template.getTitle(), template.getIcon(), template.getTemplateName());
    }
  }

  @Override
  protected LocalizeValue getActionName(PsiDirectory directory, String newName, String templateName) {
    return HCLLocalize.actionCreateTerraformFile(templateName);
  }

  @Override
  protected PsiFile createFileFromTemplate(String name, FileTemplate template, PsiDirectory dir) {
    return super.createFileFromTemplate(getDefaultFileName(name, template), template, dir);
  }

  private static String getDefaultFileName(String name, @Nullable FileTemplate template) {
    if (name == null || name.isBlank() || template == null) return name;

    TerraformTemplate terraformTemplate = null;
    for (TerraformTemplate it : TerraformTemplate.values()) {
      if (it.getTemplateName().equals(template.getName())) {
        terraformTemplate = it;
        break;
      }
    }
    if (terraformTemplate == null) return name;

    String pattern = terraformTemplate.getFileNamePattern();
    if (pattern == null) return name;
    return name + "." + pattern;
  }
}
