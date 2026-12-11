// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.refactoring;

import consulo.language.editor.refactoring.NamesValidator;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hil.HILLanguage;
import org.jspecify.annotations.Nullable;

public class IntroduceValidator {
  private final @Nullable NamesValidator myNamesValidator = NamesValidator.forLanguage(HILLanguage.INSTANCE);

  public boolean isNameValid(@Nullable String name, Project project) {
    return name != null &&
           myNamesValidator != null &&
           (myNamesValidator.isIdentifier(name, project) &&
            !myNamesValidator.isKeyword(name, project));
  }

  public boolean checkPossibleName(String name, HCLElement expression) {
    return check(name, expression) == null;
  }

  public @Nullable LocalizeValue check(String name, HCLElement psiElement) {
    if (isDefinedInScope(name, psiElement)) {
      return HCLLocalize.refactoringIntroduceVariableScopeError();
    }
    return null;
  }

  public static boolean isDefinedInScope(String name, HCLElement psiElement) {
    @SuppressWarnings("deprecation")
    Variable variable = ExtensionsKt.getTerraformModule(psiElement).findVariable(name);
    return variable != null;
  }
}
