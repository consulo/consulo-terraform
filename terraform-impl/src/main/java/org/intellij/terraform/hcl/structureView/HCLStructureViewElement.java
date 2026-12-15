// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.structureView;

import consulo.annotation.access.RequiredReadAction;
import consulo.util.concurrent.coroutine.Coroutine;
import consulo.navigation.NavigationResult;
import consulo.navigation.NavigationRequest;
import consulo.navigation.NavigateOptions;
import consulo.fileEditor.structureView.StructureViewTreeElement;
import consulo.fileEditor.structureView.tree.TreeElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.navigation.ItemPresentation;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLValue;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class HCLStructureViewElement implements StructureViewTreeElement {
  private final HCLElement element;

  public HCLStructureViewElement(HCLElement element) {
    this.element = element;
    assert PsiTreeUtil.instanceOf(element, HCLFile.class, HCLProperty.class, HCLObject.class, HCLArray.class, HCLBlock.class);
  }

  public HCLElement getElement() {
    return element;
  }

  @Override
  public Object getValue() {
    return element;
  }

  @Override
  public Coroutine<NavigationRequest, NavigationResult> navigateAsync() {
    return element.navigateAsync();
  }

  @Override
  @RequiredReadAction
  public NavigateOptions calcNavigateOptions() {
    return element.calcNavigateOptions();
  }

  @Override
  public ItemPresentation getPresentation() {
    return Objects.requireNonNull(element.getPresentation());
  }

  @Override
  public TreeElement[] getChildren() {
    HCLElement value;
    if (element instanceof HCLProperty property) {
      if (!(property.getValue() instanceof HCLValue hclValue)) return TreeElement.EMPTY_ARRAY;
      value = hclValue;
    }
    else if (element instanceof HCLBlock block) {
      HCLObject object = block.getObject();
      if (object == null) return TreeElement.EMPTY_ARRAY;
      value = object;
    }
    else {
      value = element;
    }

    List<HCLStructureViewElement> list = new ArrayList<>();
    for (PsiElement it : value.getChildren()) {
      if (it instanceof HCLObject || it instanceof HCLArray || it instanceof HCLProperty || it instanceof HCLBlock) {
        list.add(new HCLStructureViewElement((HCLElement)it));
      }
    }

    return list.toArray(new TreeElement[0]);
  }
}
