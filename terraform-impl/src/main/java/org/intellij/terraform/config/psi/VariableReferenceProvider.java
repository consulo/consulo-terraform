// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.psi;

import consulo.annotation.access.RequiredReadAction;
import consulo.document.util.TextRange;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hil.psi.HCLElementLazyReference;

import java.util.ArrayList;
import java.util.List;

public final class VariableReferenceProvider extends PsiReferenceProvider {
  public static final VariableReferenceProvider INSTANCE = new VariableReferenceProvider();

  private VariableReferenceProvider() {
  }

  static String substringBefore(String value, char c) {
    int index = value.indexOf(c);
    return index == -1 ? value : value.substring(0, index);
  }

  static String substringAfter(String value, char c) {
    int index = value.indexOf(c);
    return index == -1 ? value : value.substring(index + 1);
  }

  @Override
  @RequiredReadAction
  public PsiReference[] getReferencesByElement(PsiElement element, ProcessingContext context) {
    if (!(element instanceof HCLIdentifier identifier)) return PsiReference.EMPTY_ARRAY;
    if (!HCLPsiUtil.isPropertyKey(identifier)) return PsiReference.EMPTY_ARRAY;

    HCLElementLazyReference<HCLIdentifier> varReference = new HCLElementLazyReference<>(identifier, false, (ref, incomplete, includeFake) -> {
      HCLIdentifier refElement = ref.getElement();
      List<Variable> variables;
      if (incomplete) {
        variables = ExtensionsKt.getTerraformModule(refElement).getAllVariables();
      }
      else {
        String value = refElement.getId();
        variables = ExtensionsKt.getTerraformModule(refElement).findVariables(substringBefore(value, '.'));
      }
      List<PsiElement> result = new ArrayList<>(variables.size());
      for (Variable variable : variables) {
        result.add(variable.getDeclaration());
      }
      return result;
    });

    String value = identifier.getId();
    int dotIndex = value.indexOf('.');
    if (dotIndex != -1) {
      // Mapped variable
      // Two references: variable name (hard) and variable subvalue (soft)
      HCLElementLazyReference<HCLIdentifier> subReference = new HCLElementLazyReference<>(identifier, true, (ref, incomplete, includeFake) -> {
        HCLIdentifier refElement = ref.getElement();

        String refValue = refElement.getId();
        List<Variable> variables = ExtensionsKt.getTerraformModule(refElement).findVariables(substringBefore(refValue, '.'));
        List<HCLObject> defaults = new ArrayList<>();
        for (Variable variable : variables) {
          if (variable.getDefault() instanceof HCLObject obj) {
            defaults.add(obj);
          }
        }
        List<PsiElement> result = new ArrayList<>();
        if (incomplete) {
          for (HCLObject obj : defaults) {
            result.addAll(obj.getPropertyList());
          }
        }
        else {
          String name = substringAfter(refValue, '.');
          for (HCLObject obj : defaults) {
            HCLProperty property = obj.findProperty(name);
            if (property != null) result.add(property);
          }
        }
        return result;
      });
      varReference.setRangeInElement(new TextRange(0, dotIndex));
      subReference.setRangeInElement(new TextRange(dotIndex + 1, value.length()));
      return new PsiReference[]{varReference, subReference};
    }

    return new PsiReference[]{varReference};
  }
}
