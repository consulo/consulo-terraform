// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import com.intellij.terraform.template.TftplFileViewProviderKt;
import com.intellij.terraform.template.psi.TftplDataLanguageSegment;
import com.intellij.terraform.template.psi.TftplVisitor;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.plain.PlainTextLanguage;
import consulo.language.psi.PsiElementVisitor;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.TftplLocalize;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.hil.psi.template.TftplLanguage;

@ExtensionImpl
public class TfUnselectedDataLanguageInspection extends LocalInspectionTool {
  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    VirtualFile virtualFile = holder.getFile().getVirtualFile();
    if (virtualFile == null) return PsiElementVisitor.EMPTY_VISITOR;
    Language dataLanguage = TftplFileViewProviderKt.doComputeTemplateDataLanguage(virtualFile, holder.getProject());
    if (dataLanguage != PlainTextLanguage.INSTANCE) {
      return PsiElementVisitor.EMPTY_VISITOR;
    }
    else {
      return new TftplVisitor() {
        @Override
        public void visitDataLanguageSegment(TftplDataLanguageSegment segment) {
          holder.registerProblem(segment, TftplLocalize.inspectionUnselectedDataLanguageName().get(), ProblemHighlightType.LIKE_UNKNOWN_SYMBOL);
        }
      };
    }
  }

  @Override
  public Language getLanguage() {
    return TftplLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "TfUnselectedDataLanguage";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return TftplLocalize.inspectionUnselectedDataLanguageName();
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return TftplLocalize.inspectionPossibleTemplateGroupName();
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.WARNING;
  }
}
