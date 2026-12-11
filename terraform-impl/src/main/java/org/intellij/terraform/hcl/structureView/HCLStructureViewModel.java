// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.structureView;

import consulo.application.Application;
import consulo.codeEditor.Editor;
import consulo.fileEditor.structureView.StructureViewModel;
import consulo.fileEditor.structureView.StructureViewTreeElement;
import consulo.language.editor.structureView.StructureViewModelBase;
import consulo.language.psi.PsiFile;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.jspecify.annotations.Nullable;

public class HCLStructureViewModel extends StructureViewModelBase
  implements StructureViewModel.ElementInfoProvider, StructureViewModel.ExpandInfoProvider {
  public HCLStructureViewModel(HCLFile file, @Nullable Editor editor) {
    super(file, editor, new HCLStructureViewElement(file));
    withSuitableClasses(HCLFile.class, HCLProperty.class, HCLObject.class, HCLArray.class, HCLBlock.class);
  }

  @Override
  public boolean isAlwaysLeaf(StructureViewTreeElement element) {
    return false;
  }

  @Override
  public boolean isAlwaysShowsPlus(StructureViewTreeElement element) {
    return false;
  }

  @Override
  public boolean isAutoExpand(StructureViewTreeElement element) {
    return element.getValue() instanceof PsiFile || Application.get().isUnitTestMode();
  }

  @Override
  public boolean isSmartExpand() {
    return false;
  }
}
