// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.stack.component;

import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.ProviderType;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.UtilKt;

import java.util.Map;

public final class TfComponentHelper {
  private TfComponentHelper() {
  }

  public static Map<String, PropertyOrBlockType> getBlockProperties(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 0);
    if (type == null) return Map.of();
    if (TfComponentPsiPatterns.ConfigOfProvider.accepts(block)) {
      return getProviderProperties(block);
    }
    else if (!(block.getParent() instanceof PsiFile)) {
      return TfModelHelper.traverseParentBlockProperties(block, type);
    }

    BlockType blockType = TfComponentTypeModelKt.TfComponentRootBlocksMap.get(type);
    return blockType != null ? blockType.getProperties() : Map.of();
  }

  private static Map<String, PropertyOrBlockType> getProviderProperties(HCLBlock configBlock) {
    HCLBlock providerBlock = PsiTreeUtil.getParentOfType(configBlock, HCLBlock.class, true);
    if (providerBlock == null) return Map.of();

    TfTypeModel tfModel = TypeModelProvider.getModel(providerBlock);
    String type = UtilKt.getNameElementUnquoted(providerBlock, 1);
    ProviderType providerType = type != null && !type.isBlank() ? tfModel.getProviderType(type, providerBlock) : null;
    return providerType != null ? providerType.getProperties() : Map.of();
  }
}
