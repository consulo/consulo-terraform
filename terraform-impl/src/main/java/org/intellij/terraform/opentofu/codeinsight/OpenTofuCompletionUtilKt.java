// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu.codeinsight;

import consulo.application.util.CachedValueProvider;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiModificationTracker;
import consulo.language.psi.util.LanguageCachedValueUtil;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.terraform.icon.TerraformIconGroup;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.opentofu.patterns.OpenTofuPatterns;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class OpenTofuCompletionUtilKt {
  private OpenTofuCompletionUtilKt() {
  }

  public static List<LookupElement> findEncryptionBlocksIdsByType(PsiElement element,
                                                                  @Nullable String blockType,
                                                                  PsiElementPattern.Capture<HCLBlock> blockPattern) {
    if (blockType == null) return List.of();
    List<LookupElement> result = new ArrayList<>();
    for (HCLBlock block : findEncryptionBlockElements(element, blockPattern)) {
      if (!blockType.equals(UtilKt.getNameElementUnquoted(block, 1))) continue;
      result.add(LookupElementBuilder.create(Objects.requireNonNull(UtilKt.getNameElementUnquoted(block, 2)))
                   .withTypeText(UtilKt.getNameElementUnquoted(block, 1))
                   .withIcon(TerraformIconGroup.collectionkey()));
    }
    return result;
  }

  public static List<HCLBlock> findEncryptionBlockElements(PsiElement element, PsiElementPattern.Capture<HCLBlock> template) {
    List<HCLBlock> cachedResult = LanguageCachedValueUtil.getCachedValue(element, () -> {
      List<HCLBlock> relevantBlocks = List.of();
      HCLBlock encryptionBlock = findParentEncryptionBlock(element);
      HCLObject object = encryptionBlock != null ? encryptionBlock.getObject() : null;
      if (object != null) {
        relevantBlocks = PsiTreeUtil.getChildrenOfTypeAsList(object, HCLBlock.class);
      }
      return CachedValueProvider.Result.create(relevantBlocks, PsiModificationTracker.MODIFICATION_COUNT);
    });
    List<HCLBlock> result = new ArrayList<>();
    for (HCLBlock block : cachedResult) {
      if (template.accepts(block)) {
        result.add(block);
      }
    }
    return result;
  }

  private static @Nullable HCLBlock findParentEncryptionBlock(PsiElement element) {
    HCLBlock block = PsiTreeUtil.getParentOfType(element, HCLBlock.class, false);
    while (block != null) {
      if (OpenTofuPatterns.EncryptionBlock.accepts(block)) {
        return block;
      }
      block = PsiTreeUtil.getParentOfType(block, HCLBlock.class, true);
    }
    return null;
  }
}
