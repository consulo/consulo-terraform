// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.test.codeinsight;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.hcl.codeinsight.HclObjectKeyCompletionProvider;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.test.TfTestConstantsKt;
import org.intellij.terraform.test.patterns.TfTestPsiPatterns;
import org.jspecify.annotations.Nullable;

public final class TfTestObjectKeyCompletionProvider extends HclObjectKeyCompletionProvider {
  public static final TfTestObjectKeyCompletionProvider INSTANCE = new TfTestObjectKeyCompletionProvider();

  private TfTestObjectKeyCompletionProvider() {
  }

  @Override
  @RequiredReadAction
  public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
    HCLObject hclObject = getParentHclObject(parameters);
    if (hclObject == null) return;
    if (!(hclObject.getParent() instanceof HCLProperty componentProperty)) return;

    if (TfTestPsiPatterns.TfMockDefaultsProperty.accepts(componentProperty)) {
      HCLBlock block = PsiTreeUtil.getParentOfType(componentProperty, HCLBlock.class, true);
      if (block == null) return;
      BlockType resourceOrData = getMockResourceOrData(block);
      if (resourceOrData == null) return;

      // Here we should suggest only attribute properties
      for (PropertyOrBlockType candidate : resourceOrData.getProperties().values()) {
        if (!candidate.getComputed()) continue;
        if (hclObject.findProperty(candidate.getName()) != null) continue;
        result.addElement(TfCompletionUtil.createPropertyOrBlockType(candidate));
      }
    }
  }

  private static @Nullable BlockType getMockResourceOrData(HCLBlock block) {
    String identifier = UtilKt.getNameElementUnquoted(block, 0);
    String type = UtilKt.getNameElementUnquoted(block, 1);

    if (identifier == null || identifier.isBlank() || type == null || type.isBlank()) return null;

    return switch (identifier) {
      case TfTestConstantsKt.HCL_MOCK_RESOURCE_IDENTIFIER -> TypeModelProvider.getModel(block).getResourceType(type, block);
      case TfTestConstantsKt.HCL_MOCK_DATA_IDENTIFIER -> TypeModelProvider.getModel(block).getDataSourceType(type, block);
      default -> null;
    };
  }
}
