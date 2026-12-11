// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.terraform.config.psi.TfDocumentPsi;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

public class HCLElementLazyReference<T extends PsiElement> extends HCLElementLazyReferenceBase<T> {
  /**
   * Resolve function, receives the reference itself (the receiver of the original lambda), {@code incompleteCode} and {@code includeFake}.
   */
  @FunctionalInterface
  public interface Resolver<T extends PsiElement> {
    List<? extends PsiElement> resolve(HCLElementLazyReference<T> reference, boolean incompleteCode, boolean includeFake);
  }

  private final @Nullable Supplier<String> description;
  private final Resolver<T> doResolve;

  public HCLElementLazyReference(T from, boolean soft, Resolver<T> doResolve) {
    this(from, soft, null, doResolve);
  }

  public HCLElementLazyReference(T from, boolean soft, @Nullable Supplier<String> description, Resolver<T> doResolve) {
    super(from, soft);
    this.description = description;
    this.doResolve = doResolve;
  }

  public @Nullable Supplier<String> getDescription() {
    return description;
  }

  public Resolver<T> getDoResolve() {
    return doResolve;
  }

  @Override
  public List<? extends PsiElement> resolve(boolean incompleteCode, boolean includeFake) {
    return doResolve.resolve(this, incompleteCode, includeFake);
  }

  @Override
  public String toString() {
    if (description != null) {
      return description.get() + " " + super.toString();
    }
    return super.toString();
  }

  @Override
  public boolean isReferenceTo(PsiElement element) {
    if (element instanceof TfDocumentPsi) {
      HCLBlock block = PsiTreeUtil.getParentOfType(element, HCLBlock.class);
      if (block != null) {
        if (super.isReferenceTo(block)) return true;
      }
    }
    return super.isReferenceTo(element);
  }
}
