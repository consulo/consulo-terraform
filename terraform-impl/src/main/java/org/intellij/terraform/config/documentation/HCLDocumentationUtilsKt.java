// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.documentation;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.editor.localize.CodeInsightLocalize;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.terraform.localize.HCLLocalize;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.config.psi.TfDocumentPsi;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.hcl.psi.common.ProviderDefinedFunction;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.Set;

public final class HCLDocumentationUtilsKt {
  // FETCH_TIMEOUT (registry key "terraform.registry.connection.timeout") is not ported: documentation is not downloaded
  public static final String NO_DOC = CodeInsightLocalize.noDocumentationFound().get();
  public static final String ROOT_DOC_ANCHOR = "provider-docs-content";
  public static final Set<String> parentBlocksForDocs =
    Set.of(Constants.HCL_RESOURCE_IDENTIFIER, Constants.HCL_DATASOURCE_IDENTIFIER, Constants.HCL_PROVIDER_IDENTIFIER);

  private HCLDocumentationUtilsKt() {
  }

  @RequiredReadAction
  public static @Nullable HCLBlock getBlockForHclIdentifier(HCLIdentifier element) {
    for (PsiElement current = element; current != null && !(current instanceof PsiFile); current = current.getParent()) {
      if (current instanceof HCLBlock block
          && block.getClass() != element.getClass()
          && parentBlocksForDocs.contains(UtilKt.getNameElementUnquoted(block, 0))) {
        return block;
      }
    }
    return null;
  }

  @RequiredReadAction
  public static @Nullable HCLBlock getBlockForDocumentationLink(@Nullable TfDocumentPsi element, String blockTypeLiteral) {
    if (element == null) return null;
    HCLBlock block = PsiTreeUtil.getParentOfType(element, HCLBlock.class, true);
    while (block != null) {
      if (Objects.equals(UtilKt.getNameElementUnquoted(block, 1), blockTypeLiteral)) {
        return block;
      }
      block = PsiTreeUtil.getParentOfType(block, HCLBlock.class, true);
    }
    return null;
  }

  @RequiredReadAction
  public static String getHelpWindowHeader(@Nullable PsiElement element) {
    String providerFunctionText = getTextIfProviderFunction(element);
    if (providerFunctionText != null) return providerFunctionText;
    String requiredProviderText = getTextIfRequiredProvider(element);
    if (requiredProviderText != null) return requiredProviderText;

    if (element instanceof HCLProperty property) {
      HCLBlock block = PsiTreeUtil.getParentOfType(property, HCLBlock.class, false);
      if (TfPsiPatterns.LocalsRootBlock.accepts(block)) {
        return HCLLocalize.terraformDocLabelLocalValue0(property.getName()).get();
      }
      else {
        return HCLLocalize.terraformDocProperty0(property.getName()).get();
      }
    }
    else if (element instanceof HCLIdentifier identifier) {
      HCLBlock parentBlock = getBlockForHclIdentifier(identifier);
      String parentBlockType = null;
      if (parentBlock != null) {
        parentBlockType = UtilKt.getNameElementUnquoted(parentBlock, 1);
        if (parentBlockType == null) {
          parentBlockType = UtilKt.getNameElementUnquoted(parentBlock, 0);
        }
      }
      if (parentBlockType != null) {
        return HCLLocalize.terraformDocArgument01(parentBlockType, identifier.getId()).get();
      }
      else {
        return NO_DOC;
      }
    }
    else if (element instanceof HCLBlock block) {
      return calculateBlockDescription(block);
    }
    else if (element instanceof TfDocumentPsi documentPsi) {
      PsiElement block = documentPsi.getParent();
      return block instanceof HCLBlock hclBlock
             ? calculateBlockDescription(hclBlock)
             : HCLLocalize.terraformDocBlockType0(HCLLocalize.terraformDocGenericBlock().get(), documentPsi.getName()).get();
    }
    return NO_DOC;
  }

  @RequiredReadAction
  public static String calculateBlockDescription(HCLBlock element) {
    String type = UtilKt.getNameElementUnquoted(element, 0);
    String name = element.getName();
    if (TfPsiPatterns.RootBlock.accepts(element)) {
      if (Objects.equals(name, UtilKt.getNameElementUnquoted(element, 1))) {
        return HCLLocalize.terraformDocBlockType0(String.valueOf(type != null ? StringUtil.capitalize(type) : null), element.getName()).get();
      }
      else if (type == null) {
        return NO_DOC;
      }
      else {
        return switch (type) {
          case Constants.HCL_MODULE_IDENTIFIER -> HCLLocalize.terraformDocModule0(name).get(); // todo: add short source
          case Constants.HCL_VARIABLE_IDENTIFIER -> HCLLocalize.terraformDocInputVariable0(name).get(); // todo: add short type
          case Constants.HCL_OUTPUT_IDENTIFIER -> HCLLocalize.terraformDocOutputValue0(name).get(); // todo: add short type
          case Constants.HCL_PROVIDER_IDENTIFIER -> HCLLocalize.terraformDocProvider0(name).get();
          case Constants.HCL_RESOURCE_IDENTIFIER ->
            HCLLocalize.terraformDocResource0OfType1(name, String.valueOf(UtilKt.getNameElementUnquoted(element, 1))).get();
          case Constants.HCL_DATASOURCE_IDENTIFIER ->
            HCLLocalize.terraformDocDataSource0OfType1(name, String.valueOf(UtilKt.getNameElementUnquoted(element, 1))).get();
          case Constants.HCL_TERRAFORM_IDENTIFIER -> HCLLocalize.terraformDocTerraformConfiguration().get();
          case Constants.HCL_LOCALS_IDENTIFIER -> HCLLocalize.terraformDocLocalValues().get();
          default -> NO_DOC;
        };
      }
    }
    else {
      return NO_DOC;
    }
  }

  private static @Nullable String getTextIfProviderFunction(@Nullable PsiElement element) {
    ProviderDefinedFunction<?> function = asProviderDefinedFunction(element);
    if (function == null) return null;

    String providerName = UtilKt.getNameOrText(Objects.requireNonNull(function.getProvider()));
    String functionName = UtilKt.getNameOrText(Objects.requireNonNull(function.getFunction()));
    return HCLLocalize.terraformDocProviderFunction(functionName, providerName).get();
  }

  static @Nullable ProviderDefinedFunction<?> asProviderDefinedFunction(@Nullable PsiElement element) {
    if (element instanceof ProviderDefinedFunction<?> function) return function;
    if (element != null && element.getParent() instanceof ProviderDefinedFunction<?> function) return function;
    return null;
  }

  private static @Nullable String getTextIfRequiredProvider(@Nullable PsiElement element) {
    if (element == null) return null;
    HCLProperty providerProperty = HCLPsiUtil.getRequiredProviderProperty(element);
    if (providerProperty == null) return null;
    return HCLLocalize.terraformDocProvider0(providerProperty.getName()).get();
  }
}
