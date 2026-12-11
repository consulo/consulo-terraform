// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileFactory;
import consulo.project.Project;
import org.intellij.terraform.hil.HILFileType;

import java.util.Objects;

public class ILElementGenerator {
  private final Project project;

  public ILElementGenerator(Project project) {
    this.project = project;
  }

  public Project getProject() {
    return project;
  }

  public ILVariable createILVariable(String text) {
    PsiFile file = createDummyFile(text);
    PsiElement firstChild = file.getFirstChild();
    if (firstChild instanceof ILExpressionHolder holder) {
      return (ILVariable)Objects.requireNonNull(holder.getExpression());
    }
    return (ILVariable)Objects.requireNonNull(firstChild);
  }

  public ILSelectExpression createVarReference(String name) {
    PsiFile file = createDummyFile("var." + name);
    PsiElement firstChild = file.getFirstChild();
    if (firstChild instanceof ILExpressionHolder holder) {
      return (ILSelectExpression)Objects.requireNonNull(holder.getExpression());
    }
    return (ILSelectExpression)Objects.requireNonNull(firstChild);
  }

  public PsiFile createDummyFile(String content) {
    String code = content;
    if (!code.startsWith("${") && !code.endsWith("}")) {
      code = "${" + code + "}";
    }
    PsiFileFactory psiFileFactory = PsiFileFactory.getInstance(project);
    return psiFileFactory.createFileFromText("dummy." + HILFileType.INSTANCE.getDefaultExtension(), HILFileType.INSTANCE, code);
  }
}
