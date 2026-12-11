// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.stack.deployment;

import consulo.language.psi.PsiFile;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.UtilKt;

import java.util.Map;

public final class TfDeployHelper {
  private TfDeployHelper() {
  }

  public static Map<String, PropertyOrBlockType> getBlockProperties(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 0);
    if (type == null) return Map.of();
    if (!(block.getParent() instanceof PsiFile)) {
      return TfModelHelper.traverseParentBlockProperties(block, type);
    }

    BlockType blockType = TfDeployTypeModelKt.TfDeployRootBlocksMap.get(type);
    return blockType != null ? blockType.getProperties() : Map.of();
  }
}
