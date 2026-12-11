// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.test.codeinsight;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceBase;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.test.patterns.TfTestPsiPatterns;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class TfTestVariableReferenceProvider extends PsiReferenceProvider {
  public static final TfTestVariableReferenceProvider INSTANCE = new TfTestVariableReferenceProvider();

  private TfTestVariableReferenceProvider() {
  }

  @Override
  public PsiReference[] getReferencesByElement(PsiElement element, ProcessingContext context) {
    if (!(element instanceof HCLIdentifier identifier)) return PsiReference.EMPTY_ARRAY;
    return new PsiReference[]{new TfVariableReferenceInTfTest(identifier)};
  }

  public static class TfVariableReferenceInTfTest extends PsiReferenceBase<HCLElement> {
    public TfVariableReferenceInTfTest(HCLElement element) {
      super(element);
    }

    @Override
    @RequiredReadAction
    public @Nullable PsiElement resolve() {
      HCLProperty property = PsiTreeUtil.getParentOfType(getElement(), HCLProperty.class, true);
      if (property == null) return null;

      HCLBlock variablesBlock = PsiTreeUtil.getParentOfType(property, HCLBlock.class, true);
      if (variablesBlock == null) return null;
      if (!TfTestPsiPatterns.TfVariablesBlock.accepts(variablesBlock)) {
        return null;
      }

      Module module = TfTestHelper.getVariablesModule(variablesBlock);
      if (module == null) return null;
      List<Variable> variables = module.findVariables(property.getName());
      return variables.isEmpty() ? null : variables.get(0).getDeclaration();
    }
  }
}
