// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class HILImportBlockUtilsKt {
  private HILImportBlockUtilsKt() {
  }

  public static HilContainingBlockType guessContainingBlockType(BaseExpression expression) {
    HCLBlock containingImportBlock = PsiTreeUtil.getParentOfType(expression, HCLBlock.class);
    if (containingImportBlock == null) return HilContainingBlockType.UNSPECIFIED;
    HclType type = TfModelHelper.getBlockType(containingImportBlock);
    return type instanceof BlockType blockType &&
           (Constants.HCL_IMPORT_IDENTIFIER.equals(blockType.getLiteral()) || "moved".equals(blockType.getLiteral()))
           ? HilContainingBlockType.IMPORT_OR_MOVED_BLOCK
           : HilContainingBlockType.UNSPECIFIED;
  }

  public static @Nullable String getResourceType(HCLBlock resourceDeclaration) {
    return UtilKt.getNameElementUnquoted(resourceDeclaration, 1);
  }

  public static @Nullable String getResourceName(HCLBlock resourceDeclaration) {
    return UtilKt.getNameElementUnquoted(resourceDeclaration, 2);
  }

  public static String getResourceTypeAndName(HCLBlock resourceDeclaration) {
    List<String> parts = new ArrayList<>(2);
    String type = getResourceType(resourceDeclaration);
    if (type != null) parts.add(type);
    String name = getResourceName(resourceDeclaration);
    if (name != null) parts.add(name);
    return String.join(".", parts);
  }
}
