// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu.codeinsight;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.psi.PsiReferenceContributor;
import consulo.language.psi.PsiReferenceRegistrar;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.opentofu.patterns.OpenTofuPatterns;

@ExtensionImpl
public class OpenTofuReferenceContributor extends PsiReferenceContributor {

  @Override
  public void registerReferenceProviders(PsiReferenceRegistrar registrar) {
    registrar.registerReferenceProvider(OpenTofuPatterns.EncryptionMethodKeysPropertyValue, EncryptionBlockElementNameReferenceProvider.INSTANCE);
    registrar.registerReferenceProvider(OpenTofuPatterns.EncryptionMethodPropertyValue, EncryptionBlockElementNameReferenceProvider.INSTANCE);
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
