// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public abstract class TfDuplicatedInspectionBase extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return UtilKt.isTfOrTofuPsiFile(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    PsiFile file = holder.getFile();
    if (!TfPsiPatterns.TerraformConfigFile.accepts(file)) {
      return PsiElementVisitor.EMPTY_VISITOR;
    }

    return createVisitor(holder);
  }

  public abstract PsiElementVisitor createVisitor(ProblemsHolder holder);

  public LocalQuickFix[] getDefaultFixes(HCLElement current, List<? extends HCLElement> duplicates) {
    List<LocalQuickFix> fixes = new ArrayList<>();

    HCLElement first = null;
    for (HCLElement duplicate : duplicates) {
      if (!Objects.equals(duplicate, current)) {
        first = duplicate;
        break;
      }
    }
    if (first != null) {
      PsiFile firstFile = first.getContainingFile();
      if (firstFile != null && firstFile.getVirtualFile() != null) {
        fixes.add(new NavigateToDuplicatesQuickFix(first));
      }
    }
    PsiFile currentFile = current.getContainingFile();
    if (currentFile != null && currentFile.getVirtualFile() != null) {
      fixes.add(new ShowDuplicatesQuickFix(current, duplicates));
    }

    return fixes.toArray(LocalQuickFix.EMPTY_ARRAY);
  }
}
