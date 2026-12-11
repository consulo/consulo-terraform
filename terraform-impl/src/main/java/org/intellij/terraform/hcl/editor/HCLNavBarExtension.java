// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.editor;

import consulo.annotation.component.ExtensionImpl;
import consulo.dataContext.DataContext;
import consulo.language.Language;
import consulo.language.editor.ui.navigationBar.StructureAwareNavBarModelExtension;
import consulo.language.psi.PsiElement;
import consulo.navigation.ItemPresentation;
import consulo.ui.image.Image;
import org.intellij.terraform.config.TerraformLanguage;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class HCLNavBarExtension extends StructureAwareNavBarModelExtension {
  @Override
  @SuppressWarnings("NullAway")
  public PsiElement getLeafElement(DataContext dataProvider) {
    PsiElement leafElement = super.getLeafElement(dataProvider);
    if (leafElement instanceof HCLObject) {
      return leafElement.getParent();
    }

    return leafElement;
  }

  @Override
  public @Nullable Image getIcon(Object e) {
    if (e instanceof HCLBlock || e instanceof HCLProperty) {
      HCLElement hclElement = (HCLElement)e;
      ItemPresentation presentation = hclElement.getPresentation();
      return presentation != null ? presentation.getIcon() : null;
    }

    return null;
  }

  @Override
  public @Nullable String getPresentableText(Object e) {
    if (e instanceof HCLBlock || e instanceof HCLProperty) {
      HCLElement hclElement = (HCLElement)e;
      ItemPresentation presentation = hclElement.getPresentation();
      return presentation != null ? presentation.getPresentableText().get() : null;
    }

    return null;
  }

  @Override
  protected Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }

  // Not used by the platform: StructureAwareNavBarModelExtension compares languages strictly via getLanguage()
  public boolean isAcceptableLanguage(@Nullable PsiElement psiElement) {
    if (psiElement == null) return false;
    Language lang = psiElement.getLanguage();
    return lang instanceof HCLLanguage || lang instanceof TerraformLanguage;
  }
}
