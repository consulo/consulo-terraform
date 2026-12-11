// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.terragrunt.codeinsight;

import consulo.language.psi.PsiFile;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.terragrunt.TerragruntConstantsKt;
import org.intellij.terraform.terragrunt.model.TerragruntTypeModelKt;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.Objects;

public final class TerragruntUnitHelper {
  private TerragruntUnitHelper() {
  }

  public static final SortedSet<String> TerragruntScope = Collections.unmodifiableSortedSet(new TreeSet<>(List.of(
    TerragruntConstantsKt.TERRAGRUNT_INCLUDE,
    Constants.HCL_LOCAL_IDENTIFIER,
    TerragruntConstantsKt.TERRAGRUNT_DEPENDENCY,
    TerragruntConstantsKt.TERRAGRUNT_GENERATE,
    TerragruntConstantsKt.TERRAGRUNT_FEATURE
  )));
  public static final SortedSet<String> StackScope = Collections.unmodifiableSortedSet(new TreeSet<>(List.of(
    TerragruntConstantsKt.TERRAGRUNT_UNIT, Constants.HCL_STACK_IDENTIFIER, Constants.HCL_LOCAL_IDENTIFIER)));

  public static Map<String, PropertyOrBlockType> getBlockProperties(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 0);
    if (type == null) return Map.of();
    if (!(block.getParent() instanceof PsiFile)) {
      return TfModelHelper.traverseParentBlockProperties(block, type);
    }

    PsiFile file = Objects.requireNonNull(block.getContainingFile()).getOriginalFile();
    Map<String, BlockType> rootBlocks = org.intellij.terraform.terragrunt.UtilKt.isTerragruntStack(file)
                                        ? TerragruntTypeModelKt.StackRootBlocksMap
                                        : TerragruntTypeModelKt.TerragruntRootBlocksMap;

    BlockType blockType = rootBlocks.get(type);
    return blockType != null ? blockType.getProperties() : Map.of();
  }

  public static List<HCLBlock> collectMatchingBlocks(HCLBlock block, String keyword, String firstArgument) {
    List<HCLBlock> found = new ArrayList<>();
    PsiFile file = Objects.requireNonNull(block.getContainingFile()).getOriginalFile();

    file.acceptChildren(new HCLElementVisitor() {
      @Override
      public void visitBlock(HCLBlock block) {
        if (!keyword.equals(UtilKt.getNameElementUnquoted(block, 0))) return;

        String label = UtilKt.getNameElementUnquoted(block, 1);
        if (label == null) return;
        if (!label.equals(firstArgument)) return;

        found.add(block);
      }
    });

    return found;
  }
}
