// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform;

import consulo.language.file.LanguageFileType;
import consulo.language.psi.PsiFile;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.search.FileTypeIndex;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.fileType.FileType;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.config.TerraformFileTypeKt;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.opentofu.OpenTofuFileType;
import org.intellij.terraform.stack.component.TfComponentCompletionContributorKt;
import org.intellij.terraform.stack.deployment.TfDeployCompletionContributorKt;
import org.intellij.terraform.test.TfTestFileTypeKt;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class UtilKt {
  private UtilKt() {
  }

  public static boolean isTerraformFileExtension(@Nullable String extension) {
    return TerraformFileType.INSTANCE.getDefaultExtension().equals(extension) || TerraformFileTypeKt.TFVARS_EXTENSION.equals(extension);
  }

  public static boolean isTfOrTofuExtension(@Nullable String extension) {
    return isTerraformFileExtension(extension) || OpenTofuFileType.INSTANCE.getDefaultExtension().equals(extension);
  }

  public static boolean isTfOrTofuFile(@Nullable VirtualFile file) {
    if (file == null) return false;
    FileType fileType = file.getFileType();
    return fileType instanceof TerraformFileType || fileType instanceof OpenTofuFileType;
  }

  public static boolean isTfOrTofuPsiFile(@Nullable PsiFile file) {
    return isTerraformFile(file) || isTofuFile(file);
  }

  public static boolean isHclCompatiblePsiFile(@Nullable PsiFile file) {
    return isTfOrTofuPsiFile(file) ||
           TfComponentCompletionContributorKt.isTfComponentPsiFile(file) ||
           TfDeployCompletionContributorKt.isTfDeployPsiFile(file) ||
           org.intellij.terraform.terragrunt.UtilKt.isTerragruntPsiFile(file) ||
           TfTestFileTypeKt.isTfTestPsiFile(file);
  }

  public static boolean isTerraformFile(@Nullable PsiFile psiFile) {
    return psiFile != null && psiFile.getFileType() instanceof TerraformFileType;
  }

  public static boolean isTofuFile(@Nullable PsiFile psiFile) {
    return psiFile != null && psiFile.getFileType() instanceof OpenTofuFileType;
  }

  public static String joinCommaOr(List<String> list) {
    return switch (list.size()) {
      case 0 -> "";
      case 1 -> list.get(0);
      default -> String.join(", ", list.subList(0, list.size() - 1)) + " or " + list.get(list.size() - 1);
    };
  }

  public static boolean hasHCLLanguageFiles(Project project, Iterable<FileType> fileTypes) {
    for (FileType type : fileTypes) {
      if (!(type instanceof LanguageFileType languageFileType) || !languageFileType.getLanguage().isKindOf(HCLLanguage.INSTANCE)) {
        continue;
      }
      if (FileTypeIndex.containsFileOfType(type, GlobalSearchScope.allScope(project))) {
        return true;
      }
    }
    return false;
  }
}
