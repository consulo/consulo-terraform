// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.codeinsight;

import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionUtilCore;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.editor.completion.lookup.LookupElementPresentation;
import consulo.language.editor.completion.lookup.LookupElementRenderer;
import consulo.language.editor.completion.lookup.ParenthesesInsertHandler;
import consulo.language.psi.PsiElement;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.terraform.icon.TerraformIconGroup;
import consulo.ui.image.Image;
import consulo.util.lang.StringUtil;
import consulo.virtualFileSystem.fileType.FileType;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.config.documentation.psi.HclFakeElementPsiFactory;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.ProviderDefinedType;
import org.intellij.terraform.config.model.ProviderType;
import org.intellij.terraform.config.model.TfFunction;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hil.codeinsight.ScopeSelectInsertHandler;
import org.intellij.terraform.opentofu.OpenTofuConstants;
import org.intellij.terraform.opentofu.OpenTofuFileType;
import org.intellij.terraform.stack.component.TfComponentFileType;
import org.intellij.terraform.stack.deployment.TfDeployFileType;
import org.intellij.terraform.terragrunt.TerragruntFileType;
import org.intellij.terraform.test.TfTestFileType;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.Objects;

public final class TfCompletionUtil {
  public static final Set<String> Scopes;

  public static final SortedSet<String> GlobalScopes;

  static {
    Set<String> scopes = new LinkedHashSet<>();
    scopes.add(Constants.HCL_ACTION_IDENTIFIER);
    scopes.add(Constants.HCL_DATASOURCE_IDENTIFIER);
    scopes.add(Constants.HCL_VAR_IDENTIFIER);
    scopes.add(Constants.HCL_SELF_IDENTIFIER);
    scopes.add(Constants.HCL_PATH_IDENTIFIER);
    scopes.add(Constants.HCL_COUNT_IDENTIFIER);
    scopes.add(Constants.HCL_TERRAFORM_IDENTIFIER);
    scopes.add(Constants.HCL_LOCAL_IDENTIFIER);
    scopes.add(Constants.HCL_MODULE_IDENTIFIER);
    scopes.add(Constants.HCL_EPHEMERAL_IDENTIFIER);
    scopes.addAll(OpenTofuConstants.OpenTofuScopes);
    Scopes = Collections.unmodifiableSet(scopes);

    SortedSet<String> globalScopes = new TreeSet<>();
    globalScopes.add(Constants.HCL_VAR_IDENTIFIER);
    globalScopes.add(Constants.HCL_PATH_IDENTIFIER);
    globalScopes.add(Constants.HCL_DATASOURCE_IDENTIFIER);
    globalScopes.add(Constants.HCL_MODULE_IDENTIFIER);
    globalScopes.add(Constants.HCL_LOCAL_IDENTIFIER);
    globalScopes.add(Constants.HCL_EPHEMERAL_IDENTIFIER);
    globalScopes.addAll(OpenTofuConstants.OpenTofuScopes);
    GlobalScopes = Collections.unmodifiableSortedSet(globalScopes);
  }

  private TfCompletionUtil() {
  }

  public static LookupElementBuilder createPropertyOrBlockType(PropertyOrBlockType value) {
    return createPropertyOrBlockType(value, null, null);
  }

  public static LookupElementBuilder createPropertyOrBlockType(PropertyOrBlockType value, @Nullable String lookupString) {
    return createPropertyOrBlockType(value, lookupString, null);
  }

  public static LookupElementBuilder createPropertyOrBlockType(PropertyOrBlockType value,
                                                               @Nullable String lookupString,
                                                               @Nullable PsiElement psiElement) {
    LookupElementBuilder elementBuilder = psiElement == null
                                          ? LookupElementBuilder.create(value, lookupString != null ? lookupString : value.getName())
                                          : LookupElementBuilder.create(value, lookupString != null ? lookupString : value.getName())
                                            .withPsiElement(psiElement);
    return elementBuilder
      .withRenderer(new TfLookupElementRenderer())
      .withInsertHandler(
        value instanceof BlockType blockType ? new ResourceBlockNameInsertHandler(blockType)
                                             : value instanceof PropertyType ? ResourcePropertyInsertHandler.INSTANCE : null
      );
  }

  public static LookupElementBuilder createScopeLookup(String value) {
    return LookupElementBuilder.create(value)
      .withInsertHandler(ScopeSelectInsertHandler.INSTANCE)
      .withRenderer(new LookupElementRenderer<LookupElement>() {
        @Override
        public void renderElement(LookupElement element, LookupElementPresentation presentation) {
          presentation.setIcon(PlatformIconGroup.nodesTag());
          presentation.setItemText(element.getLookupString());
        }
      });
  }

  public static LookupElementBuilder createFunction(TfFunction function) {
    return createFunction(function, false);
  }

  public static LookupElementBuilder createFunction(TfFunction function, boolean isTerragrunt) {
    return LookupElementBuilder.create(function, function.getPresentableName())
      .withInsertHandler(function.getArguments().length == 0 ? ParenthesesInsertHandler.NO_PARAMETERS : ParenthesesInsertHandler.WITH_PARAMETERS)
      .withTailText(function.getArgumentsAsText())
      .withTypeText(function.getReturnType().getPresentableText())
      .withIcon(isTerragrunt ? TerraformIconGroup.terragrunt() : PlatformIconGroup.nodesFunction());
  }

  public static LookupElementBuilder createProviderLookup(ProviderType provider, PsiElement element) {
    LookupElementBuilder baseLookup = createProviderLookupElement(provider, element);

    FileType fileType = Objects.requireNonNull(element.getContainingFile()).getFileType();
    if (fileType == TfComponentFileType.INSTANCE || fileType == TfTestFileType.INSTANCE) return baseLookup;

    HclFakeElementPsiFactory fakeService = element.getProject().getInstance(HclFakeElementPsiFactory.class);
    return baseLookup
      .withInsertHandler(new BlockSubNameInsertHandler(provider))
      .withPsiElement(fakeService.createFakeHclBlock(provider, element.getContainingFile().getOriginalFile()));
  }

  public static LookupElementBuilder createProviderLookupElement(ProviderType provider, PsiElement element) {
    return LookupElementBuilder.create(provider, provider.getType())
      .withTailText(" " + provider.getFullName())
      .withTypeText(provider.getVersion())
      .withIcon(getLookupIcon(element));
  }

  public static HCLObject getOriginalObject(CompletionParameters parameters, HCLObject obj) {
    PsiElement at = parameters.getOriginalFile().findElementAt(obj.getTextRange().getStartOffset());
    PsiElement originalObject = at != null ? at.getParent() : null;
    return originalObject instanceof HCLObject hclObject ? hclObject : obj;
  }

  public static @Nullable String getClearTextValue(@Nullable PsiElement element) {
    if (element == null) return null;
    if (element instanceof HCLIdentifier identifier) return identifier.getId();
    if (element instanceof HCLStringLiteral literal) return literal.getValue();
    if (element.getNode() != null && element.getNode().getElementType() == HCLElementTypes.ID) return element.getText();
    if (element.getNode() != null && HCLTokenTypes.STRING_LITERALS.contains(element.getNode().getElementType())) {
      return HCLPsiUtil.stripQuotes(element.getText());
    }
    return null;
  }

  public static @Nullable String getIncomplete(CompletionParameters parameters) {
    PsiElement position = parameters.getPosition();
    String clearText = getClearTextValue(position);
    String text = clearText != null ? clearText : position.getText();
    if (CompletionUtilCore.DUMMY_IDENTIFIER_TRIMMED.equals(text)) return null;
    return StringUtil.nullize(text.replace(CompletionUtilCore.DUMMY_IDENTIFIER_TRIMMED, ""), true);
  }

  public static String buildProviderTypeText(ProviderType provider) {
    return provider.getFullName() + (!provider.getVersion().isBlank() ? " " + provider.getVersion() : "");
  }

  public static String buildResourceFullString(BlockType block) {
    if (block instanceof ProviderDefinedType providerDefinedType) {
      return providerDefinedType.getType() + " (" + buildProviderTypeText(providerDefinedType.getProvider()) + ")";
    }
    else if (block instanceof ProviderType providerType) {
      return providerType.getFullName() + " " + providerType.getVersion();
    }
    else {
      return block.getPresentableText();
    }
  }

  public static Image getLookupIcon(PsiElement element) {
    FileType fileType = Objects.requireNonNull(element.getContainingFile()).getFileType();
    if (fileType instanceof TerraformFileType || fileType == TfComponentFileType.INSTANCE || fileType == TfDeployFileType.INSTANCE ||
        fileType == TfTestFileType.INSTANCE) {
      return TerraformIconGroup.terraform();
    }
    if (fileType instanceof OpenTofuFileType) return TerraformIconGroup.opentofu();
    if (fileType instanceof TerragruntFileType) return TerraformIconGroup.terragrunt();
    return TerraformIconGroup.hashicorp();
  }
}
