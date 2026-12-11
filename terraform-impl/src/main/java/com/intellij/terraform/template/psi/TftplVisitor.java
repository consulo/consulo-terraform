// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.psi;

import consulo.language.psi.PsiElement;
import org.intellij.terraform.hil.psi.ILElementVisitor;

public class TftplVisitor extends ILElementVisitor {

  public void visitDataLanguageSegment(TftplDataLanguageSegment o) {
    visitPsiElement(o);
  }

  public void visitPsiElement(PsiElement o) {
    visitElement(o);
  }
}
