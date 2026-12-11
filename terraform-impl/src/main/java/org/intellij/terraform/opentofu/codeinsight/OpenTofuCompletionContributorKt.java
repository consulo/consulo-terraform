// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu.codeinsight;

import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.psi.PsiElement;
import consulo.terraform.icon.TerraformIconGroup;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.UtilKt;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

final class OpenTofuCompletionContributorKt {
  private OpenTofuCompletionContributorKt() {
  }

  static List<LookupElement> getEncryptionElementsTypeNames(PsiElement element, PsiElementPattern.Capture<HCLBlock> pattern) {
    List<LookupElement> result = new ArrayList<>();
    for (HCLBlock block : OpenTofuCompletionUtilKt.findEncryptionBlockElements(element, pattern)) {
      result.add(LookupElementBuilder.create(Objects.requireNonNull(UtilKt.getNameElementUnquoted(block, 1)))
                   .withIcon(TerraformIconGroup.collectionkey()));
    }
    return result;
  }
}
