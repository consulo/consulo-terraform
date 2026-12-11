// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.language.psi.PsiFile;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.ex.popup.BaseListPopupStep;
import consulo.ui.ex.popup.PopupStep;
import consulo.ui.image.Image;
import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.config.model.BlockType;
import org.jspecify.annotations.Nullable;

import java.util.List;

class SelectUnknownResourceStep extends BaseListPopupStep<BlockType> {
  private final SmartPsiElementPointer<PsiFile> pointer;

  SelectUnknownResourceStep(String title, List<BlockType> types, SmartPsiElementPointer<PsiFile> pointer) {
    super(title, types);
    this.pointer = pointer;
  }

  @Override
  public String getTextFor(@Nullable BlockType value) {
    return value != null ? TfCompletionUtil.buildResourceFullString(value)
                         : HCLLocalize.unknownResourceIdentifierInspectionDisplayName().get();
  }

  @Override
  public @Nullable Image getIconFor(@Nullable BlockType value) {
    if (value == null) {
      return PlatformIconGroup.generalQuestiondialog();
    }
    PsiFile element = pointer.getElement();
    return element != null ? TfCompletionUtil.getLookupIcon(element) : null;
  }

  @Override
  public @Nullable PopupStep onChosen(@Nullable BlockType selectedValue, boolean finalChoice) {
    if (selectedValue != null) {
      Project project = pointer.getProject();
      ImportProviderService.getInstance(project).addSelectedProvider(selectedValue, pointer);
    }
    return FINAL_CHOICE;
  }
}
