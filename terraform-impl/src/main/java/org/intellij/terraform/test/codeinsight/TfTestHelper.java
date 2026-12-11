// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.test.codeinsight;

import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.test.TfTestFileTypeKt;
import org.intellij.terraform.test.model.TfTestTypeModelKt;
import org.intellij.terraform.test.patterns.TfTestPsiPatterns;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class TfTestHelper {
  private TfTestHelper() {
  }

  public static Map<String, PropertyOrBlockType> getBlockProperties(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 0);
    if (type == null) return Map.of();

    if (TfTestPsiPatterns.TfVariablesBlock.accepts(block)) {
      return getVariablesOfTfModule(block);
    }
    else if (!(block.getParent() instanceof PsiFile)) {
      return TfModelHelper.traverseParentBlockProperties(block, type);
    }

    if (Constants.HCL_PROVIDER_IDENTIFIER.equals(type)) {
      return TfModelHelper.getProviderProperties(block);
    }
    BlockType rootBlock = getTfTestRootBlock(block, type);
    return rootBlock != null ? rootBlock.getProperties() : Map.of();
  }

  private static @Nullable BlockType getTfTestRootBlock(HCLBlock block, String type) {
    PsiFile file = Objects.requireNonNull(block.getContainingFile()).getOriginalFile();
    Map<String, BlockType> rootBlocks = TfTestFileTypeKt.isTfMockPsiFile(file)
                                        ? TfTestTypeModelKt.TfMockRootBlocksMap
                                        : TfTestTypeModelKt.TfTestRootBlocksMap;
    return rootBlocks.get(type);
  }

  private static Map<String, PropertyOrBlockType> getVariablesOfTfModule(HCLBlock block) {
    Module module = getVariablesModule(block);
    if (module == null) return Map.of();
    Map<String, PropertyOrBlockType> result = new LinkedHashMap<>();
    for (Variable variable : module.getAllVariables()) {
      String name = variable.getName();
      if (result.containsKey(name)) continue;
      HclType variableType = variable.getType();
      result.put(name, new PropertyType(name, variableType != null ? variableType : Types.Any));
    }
    return result;
  }

  private static @Nullable HCLBlock findDeclaredModuleInRunBlock(HCLBlock variablesBlock) {
    HCLBlock runBlock = PsiTreeUtil.getParentOfType(variablesBlock, HCLBlock.class, true);
    if (runBlock == null) return null;
    if (!TfTestPsiPatterns.TfRunBlock.accepts(runBlock)) {
      return null;
    }

    HCLObject object = runBlock.getObject();
    if (object == null) return null;
    for (HCLBlock child : object.getBlockList()) {
      if (TfTestPsiPatterns.TfModuleBlock.accepts(child)) return child;
    }
    return null;
  }

  public static @Nullable Module getVariablesModule(HCLBlock block) {
    PsiFile file = Objects.requireNonNull(block.getContainingFile()).getOriginalFile();
    if (TfTestFileTypeKt.isTfMockPsiFile(file)) return null;

    HCLBlock moduleBlock = findDeclaredModuleInRunBlock(block);
    return moduleBlock != null ? Module.getAsModuleBlock(moduleBlock) : ExtensionsKt.getTerraformModule(block);
  }
}
