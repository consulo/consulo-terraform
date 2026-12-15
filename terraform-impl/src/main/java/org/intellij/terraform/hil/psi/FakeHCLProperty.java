// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.util.concurrent.coroutine.Coroutine;
import consulo.navigation.NavigationResult;
import consulo.navigation.NavigationRequest;
import consulo.navigation.NavigateOptions;
import consulo.navigation.Navigatable;
import consulo.language.psi.PsiElement;
import consulo.navigation.ItemPresentation;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.impl.HCLPsiImplUtilJ;
import org.jspecify.annotations.Nullable;

public class FakeHCLProperty extends RenameableFakePsiElement implements HCLProperty {
  private final String _name;
  private final boolean dynamic;

  public FakeHCLProperty(String _name, PsiElement _parent) {
    this(_name, _parent, false);
  }

  public FakeHCLProperty(String _name, PsiElement _parent, boolean dynamic) {
    super(_parent);
    this._name = _name;
    this.dynamic = dynamic;
  }

  public boolean getDynamic() {
    return dynamic;
  }

  @Override
  public String getName() {
    return _name;
  }

  @Override
  public HCLExpression getNameElement() {
    throw new UnsupportedOperationException("FakeProperty doesn't have an name element");
  }

  // the generated HCLProperty.getValue() lacks @Nullable (Grammar-Kit does not copy it from HCLPsiImplUtilJ), but it is nullable
  @SuppressWarnings("NullAway")
  @Override
  public @Nullable HCLExpression getValue() {
    return null;
  }

  @Override
  public @Nullable PsiElement getNameIdentifier() {
    return null;
  }

  // It's impossible to navigate to fake non-existing elements
  @Override
  public Coroutine<NavigationRequest, NavigationResult> navigateAsync() {
    return Navigatable.noNavigation();
  }

  @Override
  public NavigateOptions calcNavigateOptions() {
    return NavigateOptions.NONE;
  }

  @Override
  public boolean isWritable() {
    return false;
  }

  @Override
  public ItemPresentation getPresentation() {
    return HCLPsiImplUtilJ.getPresentation(this);
  }
}
