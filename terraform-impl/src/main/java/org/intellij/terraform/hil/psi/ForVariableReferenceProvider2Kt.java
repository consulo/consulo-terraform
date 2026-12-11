// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.language.inject.InjectedLanguageManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.terraform.hcl.psi.HCLForExpression;
import org.intellij.terraform.hcl.psi.HCLForIntro;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ForVariableReferenceProvider2Kt {
  private ForVariableReferenceProvider2Kt() {
  }

  public static @Nullable HCLForExpression forDeclarationForIdentifier(Identifier id) {
    for (PsiElement element : parentsWithInjection(id)) {
      if (!(element instanceof HCLForExpression forExpr)) continue;
      boolean hasName = false;
      for (HCLIdentifier it : getIdentifiers(forExpr.getIntro())) {
        if (Objects.equals(it.getName(), id.getName())) {
          hasName = true;
          break;
        }
      }
      if (!hasName) continue;
      PsiElement container = forExpr.getIntro().getContainer();
      if (container != null && PsiTreeUtil.findCommonParent(id, container) != container) {
        return forExpr;
      }
    }
    return null;
  }

  public static List<HCLIdentifier> getIdentifiers(HCLForIntro receiver) {
    List<HCLIdentifier> result = new ArrayList<>(2);
    HCLIdentifier var1 = receiver.getVar1();
    if (var1 != null) result.add(var1);
    HCLIdentifier var2 = receiver.getVar2();
    if (var2 != null) result.add(var2);
    return result;
  }

  public static List<PsiElement> parentsWithInjection(PsiElement receiver) {
    List<PsiElement> result = new ArrayList<>();
    PsiElement element = receiver.getParent();
    while (element != null) {
      result.add(element);
      PsiElement next = element.getParent();
      if (next == null || next instanceof PsiFile) {
        element = InjectedLanguageManager.getInstance(receiver.getProject()).getInjectionHost(next != null ? next : element);
      }
      else {
        element = next;
      }
    }
    return result;
  }
}
