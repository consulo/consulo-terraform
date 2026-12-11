// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.local;

import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;

import java.util.LinkedHashMap;
import java.util.Map;

public final class LockFileParserKt {
  private LockFileParserKt() {
  }

  public static Map<String, ProviderInfo> collectProviders(PsiFile lockFile) {
    Map<String, ProviderInfo> result = new LinkedHashMap<>();
    for (HCLBlock block : PsiTreeUtil.findChildrenOfType(lockFile, HCLBlock.class)) {
      HCLElement[] nameElements = block.getNameElements();
      if (nameElements.length == 0 || !nameElements[0].getText().equals(Constants.HCL_PROVIDER_IDENTIFIER)) continue;
      ProviderInfo info = new ProviderInfo(block);
      result.put(info.getFullName(), info);
    }
    return result;
  }
}
