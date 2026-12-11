// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu.codeinsight;

import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hil.codeinsight.HilCompletionContributor;
import org.intellij.terraform.opentofu.OpenTofuConstants;
import org.intellij.terraform.opentofu.patterns.OpenTofuPatterns;

public final class EncryptionMethodsCompletionProvider extends HilCompletionContributor.SelectFromScopeCompletionProvider {
  public static final EncryptionMethodsCompletionProvider INSTANCE = new EncryptionMethodsCompletionProvider();

  private EncryptionMethodsCompletionProvider() {
    super(OpenTofuConstants.TOFU_ENCRYPTION_METHOD_BLOCK);
  }

  @Override
  public void doAddCompletions(Identifier identifier, CompletionParameters parameters, CompletionResultSet result) {
    result.addAllElements(OpenTofuCompletionContributorKt.getEncryptionElementsTypeNames(parameters.getPosition(), OpenTofuPatterns.EncryptionMethodBlock));
  }
}
