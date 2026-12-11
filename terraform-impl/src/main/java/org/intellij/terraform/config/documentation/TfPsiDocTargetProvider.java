// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.documentation;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.documentation.LanguageDocumentationProvider;
import consulo.language.psi.PsiElement;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.jspecify.annotations.Nullable;

import java.util.List;

@ExtensionImpl
public class TfPsiDocTargetProvider extends TfBaseDocumentationProvider implements LanguageDocumentationProvider {

  @RequiredReadAction
  private boolean documentationTarget(PsiElement element, @Nullable PsiElement originalElement) {
    if (element instanceof HCLBlock block) {
      String name = UtilKt.getNameElementUnquoted(block, 2);
      HCLStringLiteral blockName = originalElement != null && originalElement.getParent() instanceof HCLStringLiteral literal ? literal : null;
      if (name != null && blockName != null && name.equals(blockName.getUnquotedText())) {
        return false;
      }
    }

    return computeDocumentationTarget(element);
  }

  @Override
  @RequiredReadAction
  public @Nullable String getQuickNavigateInfo(PsiElement element, @Nullable PsiElement originalElement) {
    if (!documentationTarget(element, originalElement)) return null;
    return computeDocumentationHint(element);
  }

  @Override
  @RequiredReadAction
  public @Nullable String generateDoc(PsiElement element, @Nullable PsiElement originalElement) {
    if (!documentationTarget(element, originalElement)) return null;
    return computeDocumentation(element);
  }

  @Override
  @RequiredReadAction
  public @Nullable List<String> getUrlFor(PsiElement element, @Nullable PsiElement originalElement) {
    if (!documentationTarget(element, originalElement)) return null;
    return computeExternalUrls(element);
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
