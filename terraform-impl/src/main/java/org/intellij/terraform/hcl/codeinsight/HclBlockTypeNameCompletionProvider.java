// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.codeinsight;

import consulo.application.util.function.Processor;
import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionProvider;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.pattern.PsiFilePattern;
import consulo.language.psi.PsiElement;
import consulo.language.util.ProcessingContext;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.ex.action.IdeActions;
import consulo.ui.ex.keymap.util.KeymapUtil;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.codeinsight.BlockSubNameInsertHandler;
import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.config.documentation.psi.HclFakeElementPsiFactory;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.ProviderDefinedType;
import org.intellij.terraform.config.model.ProviderTier;
import org.intellij.terraform.config.model.ProviderType;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.patterns.HCLPatterns;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.opentofu.OpenTofuConstants;
import org.intellij.terraform.opentofu.model.OpenTofuTypeModelKt;
import org.intellij.terraform.test.TfTestConstantsKt;

import java.util.Iterator;
import java.util.Map;
import java.util.stream.Stream;

import static consulo.language.pattern.PlatformPatterns.psiElement;
import java.util.Objects;

public final class HclBlockTypeNameCompletionProvider implements CompletionProvider {
  public static final HclBlockTypeNameCompletionProvider INSTANCE = new HclBlockTypeNameCompletionProvider();

  private HclBlockTypeNameCompletionProvider() {
  }

  @Override
  public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
    PsiElement position = parameters.getPosition();
    doCompletion(position, parameters, result, it -> {
      result.addElement(it);
      return !result.isStopped();
    });
  }

  private static boolean doCompletion(PsiElement position,
                                      CompletionParameters parameters,
                                      CompletionResultSet result,
                                      Processor<LookupElement> consumer) {
    PsiElement parent = position.getParent();
    PsiElement obj;
    if (parent instanceof HCLIdentifier) {
      obj = parent;
    }
    else if (parent instanceof HCLStringLiteral) {
      obj = parent;
    }
    // The next line for the case of two IDs (not Identifiers) nearby (start of block in an empty file)
    else if (HCLTokenTypes.IDENTIFYING_LITERALS.contains(position.getNode().getElementType())) {
      obj = position;
    }
    else {
      return true;
    }
    PsiElement previousNonSpace = HCLPsiUtil.getPrevSiblingNonWhiteSpace(obj);
    String type = TfCompletionUtil.getClearTextValue(previousNonSpace);
    if (type == null) return true;

    TfTypeModel typeModel = TypeModelProvider.getModel(position);
    Map<String, String> localProviders = TfTypeModel.collectProviderLocalNames(position);
    boolean showAllProviders = parameters.getInvocationCount() > 1;
    if (!showAllProviders) {
      String message = HCLLocalize.popupAdvertisementPressToShowPartnerCommunityProviders(
        KeymapUtil.getFirstKeyboardShortcutText(IdeActions.ACTION_CODE_COMPLETION)).get();
      result.addLookupAdvertisement(message);
    }

    Stream<? extends LookupElement> lookupElements;
    switch (type) {
      case Constants.HCL_RESOURCE_IDENTIFIER -> lookupElements =
        typeModel.allResources().stream()
          .filter(it -> shouldSuggestByProvider(it.getProvider(), localProviders, showAllProviders))
          .map(it -> buildProviderDefinedLookupElement(it, position));
      case Constants.HCL_DATASOURCE_IDENTIFIER -> lookupElements =
        typeModel.allDataSources().stream()
          .filter(it -> shouldSuggestByProvider(it.getProvider(), localProviders, showAllProviders))
          .map(it -> buildProviderDefinedLookupElement(it, position));
      case Constants.HCL_EPHEMERAL_IDENTIFIER -> lookupElements =
        typeModel.allEphemeralResources().stream()
          .filter(it -> shouldSuggestByProvider(it.getProvider(), localProviders, showAllProviders))
          .map(it -> buildProviderDefinedLookupElement(it, position));
      case Constants.HCL_ACTION_IDENTIFIER -> lookupElements =
        typeModel.allActions().stream()
          .filter(it -> shouldSuggestByProvider(it.getProvider(), localProviders, showAllProviders))
          .map(it -> buildProviderDefinedLookupElement(it, position));
      case Constants.HCL_PROVIDER_IDENTIFIER -> lookupElements =
        typeModel.allProviders().stream()
          .filter(it -> shouldSuggestByProvider(it, localProviders, showAllProviders))
          .map(it -> TfCompletionUtil.createProviderLookup(it, position));
      case TfTestConstantsKt.HCL_MOCK_PROVIDER_IDENTIFIER -> lookupElements =
        typeModel.allProviders().stream()
          .filter(it -> shouldSuggestByProvider(it, localProviders, showAllProviders))
          .map(it -> TfCompletionUtil.createProviderLookup(it, position));
      case TfTestConstantsKt.HCL_MOCK_RESOURCE_IDENTIFIER -> lookupElements =
        typeModel.allResources().stream()
          .filter(it -> shouldSuggestByProvider(it.getProvider(), localProviders, showAllProviders))
          .map(it -> buildProviderDefinedLookupElement(it, position, false));
      case TfTestConstantsKt.HCL_MOCK_DATA_IDENTIFIER -> lookupElements =
        typeModel.allDataSources().stream()
          .filter(it -> shouldSuggestByProvider(it.getProvider(), localProviders, showAllProviders))
          .map(it -> buildProviderDefinedLookupElement(it, position, false));
      case Constants.HCL_PROVISIONER_IDENTIFIER -> lookupElements =
        typeModel.getProvisioners().stream()
          .map(it -> buildLookupElement(it, it.getType(), position));
      case Constants.HCL_BACKEND_IDENTIFIER -> lookupElements =
        typeModel.getBackends().stream()
          .map(it -> buildLookupElement(it, it.getType(), position));
      case OpenTofuConstants.TOFU_KEY_PROVIDER -> lookupElements =
        OpenTofuTypeModelKt.encryptionKeyProviders.values().stream()
          .map(it -> buildLookupElement(it, it.getType(), position));
      case OpenTofuConstants.TOFU_ENCRYPTION_METHOD_BLOCK -> lookupElements =
        OpenTofuTypeModelKt.encryptionMethods.values().stream()
          .map(it -> buildLookupElement(it, it.getType(), position));
      default -> {
        return true;
      }
    }

    Iterator<? extends LookupElement> iterator = lookupElements.iterator();
    while (iterator.hasNext()) {
      if (!consumer.process(iterator.next())) return false;
    }
    return true;
  }

  private static boolean shouldSuggestByProvider(ProviderType provider,
                                                 Map<String, String> localProviders,
                                                 boolean showAllProviders) {
    return showAllProviders || ProviderTier.PreferedProviders.contains(provider.getTier()) ||
           localProviders.containsValue(provider.getFullName());
  }

  // Lookup element builders
  private static LookupElementBuilder buildProviderDefinedLookupElement(ProviderDefinedType it, PsiElement position) {
    return buildProviderDefinedLookupElement(it, position, true);
  }

  private static LookupElementBuilder buildProviderDefinedLookupElement(ProviderDefinedType it,
                                                                        PsiElement position,
                                                                        boolean needToInsertProvider) {
    LookupElementBuilder lookupElement = LookupElementBuilder.create(it, it.getType())
      .withTypeText(TfCompletionUtil.buildProviderTypeText(it.getProvider()))
      .withIcon(TfCompletionUtil.getLookupIcon(position));

    if (!needToInsertProvider) return lookupElement;

    return lookupElement
      .withInsertHandler(new BlockSubNameInsertHandler((BlockType)it))
      .withPsiElement(fakeFactory(position).createFakeHclBlock(it, Objects.requireNonNull(position.getContainingFile()).getOriginalFile()));
  }

  private static LookupElementBuilder buildLookupElement(BlockType it, String typeName, PsiElement position) {
    return LookupElementBuilder.create(typeName)
      .withTypeText(it.getDescription(), true)
      .withIcon(TfCompletionUtil.getLookupIcon(position))
      .withInsertHandler(new BlockSubNameInsertHandler(it))
      .withPsiElement(fakeFactory(position).createFakeHclBlock(it.getLiteral(), typeName, Objects.requireNonNull(position.getContainingFile()).getOriginalFile()));
  }

  private static HclFakeElementPsiFactory fakeFactory(PsiElement position) {
    return position.getProject().getInstance(HclFakeElementPsiFactory.class);
  }

  // Psi Patterns
  private static PsiElementPattern.Capture<PsiElement> topLevelBlockNamePattern(PsiFilePattern.Capture<HCLFile> filePattern) {
    return UtilKt.afterSiblingSkipping2(
      psiElement().withElementType(HCLTokenTypes.IDENTIFYING_LITERALS)
        .inFile(filePattern)
        .withParent(HCLPatterns.FileOrBlock),
      HCLPatterns.WhiteSpace, HCLPatterns.IdentifierOrStringLiteralOrSimple);
  }

  private static PsiElementPattern.Capture<PsiElement> nestedBlockNamePattern(PsiFilePattern.Capture<HCLFile> filePattern) {
    return psiElement().withElementType(HCLTokenTypes.IDENTIFYING_LITERALS)
      .inFile(filePattern)
      .withParent(UtilKt.afterSiblingSkipping2(psiElement().and(HCLPatterns.IdentifierOrStringLiteral),
                                               HCLPatterns.WhiteSpace, HCLPatterns.IdentifierOrStringLiteralOrSimple))
      .withSuperParent(2, HCLPatterns.FileOrBlock);
  }

  public void registerTo(CompletionContributor contributor, PsiFilePattern.Capture<HCLFile> filePattern) {
    contributor.extend(CompletionType.BASIC, topLevelBlockNamePattern(filePattern), this);
    contributor.extend(CompletionType.BASIC, nestedBlockNamePattern(filePattern), this);
  }
}
