// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.psi;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.hil.psi.HCLElementLazyReference;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleVariableReferenceProvider extends PsiReferenceProvider {
  public static final ModuleVariableReferenceProvider INSTANCE = new ModuleVariableReferenceProvider();

  private ModuleVariableReferenceProvider() {
  }

  @Override
  @RequiredReadAction
  public PsiReference[] getReferencesByElement(PsiElement element, ProcessingContext context) {
    if (!(element instanceof HCLIdentifier identifier)) return PsiReference.EMPTY_ARRAY;
    if (!HCLPsiUtil.isPropertyKey(identifier)) return PsiReference.EMPTY_ARRAY;

    HCLBlock block = PsiTreeUtil.getParentOfType(identifier, HCLBlock.class, true);
    if (block == null) return PsiReference.EMPTY_ARRAY;

    String type = UtilKt.getNameElementUnquoted(block, 0);
    if (type == null) return PsiReference.EMPTY_ARRAY;
    if (!"module".equals(type)) return PsiReference.EMPTY_ARRAY;

    if (Module.getAsModuleBlock(block) == null) return PsiReference.EMPTY_ARRAY;

    return new PsiReference[]{new HCLElementLazyReference<>(identifier, false, (ref, incomplete, includeFake) -> {
      HCLIdentifier refElement = ref.getElement();
      HCLBlock refBlock = PsiTreeUtil.getParentOfType(refElement, HCLBlock.class, true);
      if (refBlock == null) return Collections.<PsiElement>emptyList();
      String refType = UtilKt.getNameElementUnquoted(refBlock, 0);
      if (refType == null) return Collections.<PsiElement>emptyList();
      if (!"module".equals(refType)) return Collections.<PsiElement>emptyList();
      Module module = Module.getAsModuleBlock(refBlock);
      if (module == null) return Collections.<PsiElement>emptyList();

      List<Variable> variables;
      if (incomplete) {
        variables = module.getAllVariables();
      }
      else {
        String value = refElement.getId();
        int dot = value.indexOf('.');
        variables = module.findVariables(dot >= 0 ? value.substring(0, dot) : value);
      }
      List<PsiElement> result = new ArrayList<>(variables.size());
      for (Variable variable : variables) {
        result.add(variable.getDeclaration());
      }
      return result;
    })};
  }
}
