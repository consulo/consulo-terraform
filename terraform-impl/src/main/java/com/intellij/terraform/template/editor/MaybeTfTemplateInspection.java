// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import com.intellij.terraform.template.model.TemplateFuncVariableCollectorKt;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.language.psi.SmartPointerManager;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.TftplLocalize;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.runtime.TfProjectSettings;
import org.jspecify.annotations.Nullable;
import java.util.Objects;

@ExtensionImpl
public class MaybeTfTemplateInspection extends LocalInspectionTool {
  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    VirtualFile virtualFile = holder.getFile().getVirtualFile();
    if (virtualFile == null || TfRemoveFileTypeAssociationIntentionKt.isFileWithAlreadyOverriddenTemplateType(virtualFile)
        || TfProjectSettings.getInstance(holder.getProject()).isIgnoredTemplateCandidate(virtualFile.getUrl())
        || !isPossibleTemplateFile(holder.getFile())
    ) {
      return PsiElementVisitor.EMPTY_VISITOR;
    }

    return new PsiElementVisitor() {
      @Override
      @RequiredReadAction
      public void visitFile(PsiFile psiFile) {
        holder.registerProblem(psiFile,
                               TftplLocalize.inspectionPossibleTemplateName().get(),
                               new TfConsiderFileATemplateFix(Objects.requireNonNull(psiFile.getVirtualFile())),
                               new TfIgnoreTemplateCandidateFix(SmartPointerManager.getInstance(psiFile.getProject()).createSmartPsiElementPointer(psiFile))
        );
      }
    };
  }

  @RequiredReadAction
  private static boolean isPossibleTemplateFile(PsiFile file) {
    return !TemplateFuncVariableCollectorKt.findTemplateUsage(file).isEmpty();
  }

  @Override
  public @Nullable Language getLanguage() {
    return null;
  }

  @Override
  public String getShortName() {
    return "MaybeTfTemplateInspection";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return TftplLocalize.inspectionPossibleTemplateName();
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
