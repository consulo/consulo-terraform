// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu.codeinsight;

import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.opentofu.patterns.OpenTofuPatterns;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class OpenTofuReferenceContributorKt {
  private OpenTofuReferenceContributorKt() {
  }

  public static List<HCLBlock> findEncryptionElementByFQN(@Nullable String fqn, PsiElement element) {
    if (fqn == null) return List.of();
    HCLBlock terraformBlock = null;
    for (HCLBlock elem : PsiTreeUtil.getChildrenOfTypeAsList(element.getContainingFile(), HCLBlock.class)) {
      if (TfPsiPatterns.TerraformRootBlock.accepts(elem)) {
        terraformBlock = elem;
        break;
      }
    }
    HCLObject terraformObject = terraformBlock != null ? terraformBlock.getObject() : null;
    HCLBlock encryptionBlock = null;
    if (terraformObject != null) {
      for (HCLBlock elem : PsiTreeUtil.getChildrenOfTypeAsList(terraformObject, HCLBlock.class)) {
        if (OpenTofuPatterns.EncryptionBlock.accepts(elem)) {
          encryptionBlock = elem;
          break;
        }
      }
    }
    if (encryptionBlock == null) return List.of();
    String[] parts = fqn.split("\\.", -1);
    if (parts.length <= 2) return List.of();
    String blockType = parts[0];
    String type = parts[1];
    String id = parts[2];
    List<HCLBlock> result = new ArrayList<>();
    HCLObject encryptionObject = encryptionBlock.getObject();
    if (encryptionObject != null) {
      encryptionObject.acceptChildren(new HCLElementVisitor() {
        @Override
        public void visitBlock(HCLBlock block) {
          if (blockType.equals(UtilKt.getNameElementUnquoted(block, 0))
              && type.equals(UtilKt.getNameElementUnquoted(block, 1))
              && id.equals(UtilKt.getNameElementUnquoted(block, 2))
          ) {
            result.add(block);
          }
        }
      });
    }
    return result;
  }
}
