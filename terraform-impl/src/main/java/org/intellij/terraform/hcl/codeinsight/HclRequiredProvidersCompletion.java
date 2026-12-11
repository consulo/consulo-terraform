// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.codeinsight;

import consulo.document.Document;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionProvider;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionSorter;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementWeigher;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import consulo.project.Project;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.ProviderTier;
import org.intellij.terraform.config.model.ProviderType;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.config.psi.TfElementGenerator;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.patterns.HCLPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.stack.component.TfComponentCompletionContributorKt;
import org.intellij.terraform.stack.component.TfComponentPsiPatterns;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class HclRequiredProvidersCompletion implements CompletionProvider {
  public static final HclRequiredProvidersCompletion INSTANCE = new HclRequiredProvidersCompletion();

  private static final CompletionSorter ProviderSorter = CompletionSorter.emptySorter().weigh(
    new LookupElementWeigher("tf.providers.weigher") {
      @Override
      public Integer weigh(LookupElement element) {
        ProviderType providerType = element.getObject() instanceof ProviderType type ? type : null;
        return providerType != null && ProviderTier.PreferedProviders.contains(providerType.getTier()) ? 0 : 1;
      }
    }
  );

  private HclRequiredProvidersCompletion() {
  }

  @Override
  public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
    PsiElement element = parameters.getOriginalPosition();
    if (element == null) return;
    PsiElement parentElement = element.getParent();
    PsiElement superParent = parentElement != null ? parentElement.getParent() : null;

    // Completion of all types of providers
    PsiElementPattern.Capture<HCLBlock> requiredProviderBlock = getRequiredProviderBlock(Objects.requireNonNull(element.getContainingFile()));
    if (requiredProviderBlock == null) return;
    if (requiredProviderBlock.accepts(superParent)) {
      String prefix = result.getPrefixMatcher().getPrefix();
      List<LookupElement> providers = TypeModelProvider.getModel(element).allProviders().stream()
        .filter(it -> it.getType().startsWith(prefix))
        .map(it -> buildLookupForRequiredProvider(it, element))
        .toList();

      result.withRelevanceSorter(ProviderSorter).addAllElements(providers);
    }
    // Completion properties in the required provider type
    else {
      HCLObject parent = PsiTreeUtil.getParentOfType(element, HCLObject.class, true);
      if (parent == null) return;
      if (!providerPropertyPattern(requiredProviderBlock).accepts(parent.getParent())) {
        return;
      }

      List<LookupElement> properties = new ArrayList<>();
      for (PropertyType it : requiredProviderProperties(Objects.requireNonNull(element.getContainingFile()))) {
        if (parent.findProperty(it.getName()) == null) {
          properties.add(TfCompletionUtil.createPropertyOrBlockType(it));
        }
      }
      result.addAllElements(properties);
    }
  }

  public void registerTo(CompletionContributor contributor, PsiElementPattern.Capture<HCLBlock> requiredProviderBlock) {
    contributor.extend(CompletionType.BASIC, providerIdentifierPattern(requiredProviderBlock), this);
    contributor.extend(CompletionType.BASIC, identifierOfProviderPropertyPattern(requiredProviderBlock), this);
  }

  // Psi patterns
  private static PsiElementPattern.Capture<PsiElement> providerIdentifierPattern(PsiElementPattern.Capture<HCLBlock> requiredProviderBlock) {
    return PlatformPatterns.psiElement().withElementType(HCLTokenTypes.IDENTIFYING_LITERALS)
      .withParent(HCLPatterns.Object)
      .withSuperParent(2, requiredProviderBlock);
  }

  private static PsiElementPattern.Capture<PsiElement> identifierOfProviderPropertyPattern(PsiElementPattern.Capture<HCLBlock> requiredProviderBlock) {
    return PlatformPatterns.psiElement().withElementType(HCLElementTypes.ID)
      .inside(HCLPatterns.Object.withParent(providerPropertyPattern(requiredProviderBlock)));
  }

  private static PsiElementPattern.Capture<HCLProperty> providerPropertyPattern(PsiElementPattern.Capture<HCLBlock> requiredProviderBlock) {
    return PlatformPatterns.psiElement(HCLProperty.class)
      .withParent(HCLPatterns.Object)
      .withSuperParent(2, requiredProviderBlock);
  }

  private static LookupElement buildLookupForRequiredProvider(ProviderType provider, PsiElement element) {
    return TfCompletionUtil.createProviderLookupElement(provider, element).withInsertHandler((context, item) -> {
      Project project = context.getProject();
      HCLProperty providerProperty = new TfElementGenerator(project).createRequiredProviderProperty(provider);
      Document document = context.getDocument();
      document.replaceString(context.getStartOffset(), context.getTailOffset(), providerProperty.getText());
      PsiDocumentManager.getInstance(project).commitDocument(document);

      // It's safe to assume the current file contains a Terraform block with 'required_providers' for .tf file
      PsiFile file = context.getFile();
      PsiElementPattern.Capture<HCLBlock> rootBlockPattern = getRootBlock(file);
      if (rootBlockPattern == null) return;
      HCLBlock rootBlock = null;
      for (HCLBlock it : PsiTreeUtil.getChildrenOfTypeAsList(file, HCLBlock.class)) {
        if (rootBlockPattern.accepts(it)) {
          rootBlock = it;
          break;
        }
      }
      if (rootBlock == null) return;
      CodeStyleManager.getInstance(project).reformatText(rootBlock.getContainingFile(), List.of(rootBlock.getTextRange()));
    });
  }

  private static PsiElementPattern.@Nullable Capture<HCLBlock> getRequiredProviderBlock(PsiFile psiFile) {
    if (UtilKt.isTfOrTofuPsiFile(psiFile)) return TfPsiPatterns.TfRequiredProvidersBlock;
    if (TfComponentCompletionContributorKt.isTfComponentPsiFile(psiFile)) return TfComponentPsiPatterns.TfComponentRequiredProviders;
    return null;
  }

  private static PsiElementPattern.@Nullable Capture<HCLBlock> getRootBlock(PsiFile psiFile) {
    if (UtilKt.isTfOrTofuPsiFile(psiFile)) return TfPsiPatterns.TerraformRootBlock;
    if (TfComponentCompletionContributorKt.isTfComponentPsiFile(psiFile)) return TfComponentPsiPatterns.TfComponentRequiredProviders;
    return null;
  }

  private static List<PropertyType> requiredProviderProperties(PsiFile psiFile) {
    List<PropertyType> result = new ArrayList<>();
    result.add(new PropertyType(Constants.HCL_SOURCE_IDENTIFIER, Types.String));
    result.add(new PropertyType(Constants.HCL_VERSION_IDENTIFIER, Types.String));

    if (UtilKt.isTfOrTofuPsiFile(psiFile)) result.add(new PropertyType(Constants.HCL_CONFIGURATION_ALIASES, Types.Array));
    return result;
  }
}
