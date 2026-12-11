// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import consulo.language.LanguageMatcher;
import consulo.language.editor.DaemonCodeAnalyzer;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.file.LanguageFileType;
import consulo.language.psi.scope.DelegatingGlobalSearchScope;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.fileType.FileType;
import org.intellij.terraform.hcl.HCLLanguage;
import org.jspecify.annotations.Nullable;

public final class ModuleKt {
  private ModuleKt() {
  }

  public static GlobalSearchScope restrictToTerraformFiles(GlobalSearchScope receiver, Project project) {
    LanguageMatcher matcher = LanguageMatcher.matchWithDialects(HCLLanguage.INSTANCE);
    return new DelegatingGlobalSearchScope(receiver, "restrictToTerraformFiles") {
      @Override
      public boolean contains(VirtualFile file) {
        if (!super.contains(file)) return false;
        FileType fileType = file.getFileType();
        return fileType instanceof LanguageFileType languageFileType && matcher.matchesLanguage(languageFileType.getLanguage());
      }
    };
  }

  public static boolean isDeepVariableSearchEnabled() {
    return TfAdvancedSettings.getInstance().isVariablesDeepSearch();
  }

  public static @Nullable LocalQuickFix createDisableDeepVariableSearchQuickFix() {
    if (!isDeepVariableSearchEnabled()) return null;

    return new LocalQuickFix() {
      @Override
      public boolean startInWriteAction() {
        return false;
      }

      @Override
      public LocalizeValue getName() {
        return HCLLocalize.disableDeepVariableSearch();
      }

      @Override
      public void applyFix(Project project, ProblemDescriptor descriptor) {
        TfAdvancedSettings.getInstance().setVariablesDeepSearch(false);
        DaemonCodeAnalyzer.getInstance(project).restart("createDisableDeepVariableSearchQuickFix");
      }
    };
  }
}
