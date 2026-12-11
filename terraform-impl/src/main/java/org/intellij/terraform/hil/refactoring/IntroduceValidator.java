// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.refactoring;

import consulo.language.editor.refactoring.NamesValidator;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hil.HILLanguage;
import org.intellij.terraform.hil.psi.ILExpression;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public class IntroduceValidator {
  private final NamesValidator myNamesValidator = Objects.requireNonNull(NamesValidator.forLanguage(HILLanguage.INSTANCE));

  public boolean isNameValid(@Nullable String name, Project project) {
    return name != null &&
           (myNamesValidator.isIdentifier(name, project) &&
            !myNamesValidator.isKeyword(name, project));
  }

  public boolean checkPossibleName(String name, ILExpression expression) {
    return check(name, expression) == null;
  }

  public @Nullable LocalizeValue check(String name, ILExpression psiElement) {
    if (isDefinedInScope(name, psiElement)) {
      return HCLLocalize.refactoringIntroduceVariableScopeError();
    }
    return null;
  }

  @SuppressWarnings("deprecation")
  public static boolean isDefinedInScope(String name, ILExpression psiElement) {
    HCLElement host = ILExpressionBaseKt.getHCLHost(psiElement);
    if (host == null) return true; // TODO: Check whether return needed here
    Module module = ExtensionsKt.getTerraformModule(host);
    Variable variable = module.findVariable(name);
    return variable != null;
  }
}
