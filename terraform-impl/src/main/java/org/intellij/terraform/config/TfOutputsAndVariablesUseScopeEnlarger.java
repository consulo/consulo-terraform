// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import consulo.annotation.component.ExtensionImpl;
import consulo.content.scope.SearchScope;
import consulo.language.psi.PsiElement;
import consulo.language.psi.UseScopeEnlarger;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.util.ModuleUtilCore;
import consulo.module.Module;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class TfOutputsAndVariablesUseScopeEnlarger implements UseScopeEnlarger {

  @Override
  public @Nullable SearchScope getAdditionalUseScope(PsiElement element) {
    if (!(element instanceof HCLElement)) return null;
    if (!UtilKt.isTfOrTofuPsiFile(element.getContainingFile())) return null;
    if (!(element instanceof HCLBlock block)) return null;

    if (!TfPsiPatterns.VariableRootBlock.accepts(block) && !TfPsiPatterns.OutputRootBlock.accepts(block)) return null;

    Module module = ModuleUtilCore.findModuleForPsiElement(element);
    if (module != null) {
      return GlobalSearchScope.moduleWithDependentsScope(module);
    }
    return GlobalSearchScope.projectScope(element.getProject());
  }
}
