// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.psi;

import consulo.util.concurrent.coroutine.Coroutine;
import consulo.navigation.NavigationResult;
import consulo.navigation.NavigationRequest;
import consulo.navigation.Navigatable;
import consulo.application.progress.ProgressManager;
import consulo.language.Language;
import consulo.language.impl.psi.FakePsiElement;
import consulo.language.psi.ElementManipulator;
import consulo.language.psi.ElementManipulators;
import consulo.language.psi.PsiElement;
import consulo.language.psi.SmartPointerManager;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.language.psi.SyntheticElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.platform.Platform;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.documentation.TfWebDocUrlProvider;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.common.ProviderDefinedFunction;
import org.jspecify.annotations.Nullable;

import java.util.List;

public class TfDocumentPsi extends FakePsiElement implements HCLElement, SyntheticElement {
  private final PsiElement element;
  private final String text;

  private final @Nullable PsiElement parentElement;

  //assuming that PsiElement is created under ReadAction in platform code
  private final @Nullable SmartPsiElementPointer<PsiElement> parentPointer;

  public TfDocumentPsi(PsiElement element, String text) {
    this.element = element;
    this.text = text;
    PsiElement parent = element.getParent();
    this.parentElement = parent instanceof ProviderDefinedFunction<?> ? parent : PsiTreeUtil.getParentOfType(element, HCLBlock.class, true);
    this.parentPointer = parentElement != null ? SmartPointerManager.createPointer(parentElement) : null;
  }

  public PsiElement getElement() {
    return element;
  }

  @Override
  public @Nullable PsiElement getParent() {
    return parentElement;
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }

  @Override
  public Coroutine<NavigationRequest, NavigationResult> navigateAsync() {
    return Navigatable.uiNavigation(request -> ProgressManager.getInstance().runProcessWithProgressSynchronously(() -> {
      if (parentPointer == null) return;
      List<@Nullable String> urls = TfWebDocUrlProvider.INSTANCE.getDocumentationUrl(parentPointer);
      String url = urls.isEmpty() ? null : urls.get(0);
      if (url != null) {
        Platform.current().openInBrowser(url);
      }
    }, HCLLocalize.progressTitleOpeningTerraformDocumentation(), true, getProject()));
  }

  @Override
  public PsiElement setName(String name) {
    ElementManipulator<PsiElement> manipulator = ElementManipulators.getManipulator(element);
    if (manipulator == null) return this;
    PsiElement newElement = manipulator.handleContentChange(element, name);
    if (newElement == null) return this;
    return new TfDocumentPsi(newElement, name);
  }

  @Override
  public LocalizeValue getPresentableText() {
    return LocalizeValue.of(text);
  }

  @Override
  public String getName() {
    return text;
  }
}
