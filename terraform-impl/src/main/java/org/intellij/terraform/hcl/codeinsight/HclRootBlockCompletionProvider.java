// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.codeinsight;

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionProvider;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionSorter;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementWeigher;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.pattern.PsiFilePattern;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.patterns.HCLPatterns;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.stack.component.TfComponentCompletionContributorKt;
import org.intellij.terraform.stack.component.TfComponentTypeModelKt;
import org.intellij.terraform.stack.deployment.TfDeployCompletionContributorKt;
import org.intellij.terraform.stack.deployment.TfDeployTypeModelKt;
import org.intellij.terraform.terragrunt.model.TerragruntTypeModelKt;
import org.intellij.terraform.test.TfTestFileTypeKt;
import org.intellij.terraform.test.model.TfTestTypeModelKt;

import java.util.ArrayList;
import java.util.List;

import static consulo.language.pattern.PlatformPatterns.psiElement;
import java.util.Objects;

public final class HclRootBlockCompletionProvider implements CompletionProvider {
  public static final HclRootBlockCompletionProvider INSTANCE = new HclRootBlockCompletionProvider();

  private static final CompletionSorter HclRootElementsSorter = CompletionSorter.emptySorter().weigh(new LookupElementWeigher("hcl.root.element.weigher") {
    @Override
    public Comparable weigh(LookupElement element) {
      Object object = element.getObject();
      if (object instanceof BlockType) return 0;
      if (object instanceof PropertyType) return 1;
      return 10;
    }
  });

  private HclRootBlockCompletionProvider() {
  }

  @Override
  public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
    PsiElement position = parameters.getPosition();
    if (position.getParent() == null) return;

    PsiFile psiFile = Objects.requireNonNull(position.getContainingFile()).getOriginalFile();
    List<? extends PropertyOrBlockType> rootBlocks;
    if (UtilKt.isTfOrTofuPsiFile(psiFile)) {
      rootBlocks = TfTypeModel.getAllRootBlocks(psiFile.getFileType());
    }
    else if (TfComponentCompletionContributorKt.isTfComponentPsiFile(psiFile)) {
      rootBlocks = TfComponentTypeModelKt.TfComponentRootBlocks;
    }
    else if (TfDeployCompletionContributorKt.isTfDeployPsiFile(psiFile)) {
      rootBlocks = TfDeployTypeModelKt.TfDeployRootBlocks;
    }
    else if (TfTestFileTypeKt.isTfTestPsiFile(psiFile)) {
      rootBlocks = TfTestFileTypeKt.isTfMockPsiFile(psiFile) ? TfTestTypeModelKt.TfMockRootBlocks : TfTestTypeModelKt.TfTestRootBlocks;
    }
    else if (org.intellij.terraform.terragrunt.UtilKt.isTerragruntPsiFile(psiFile)) {
      rootBlocks = org.intellij.terraform.terragrunt.UtilKt.isTerragruntStack(psiFile)
                   ? TerragruntTypeModelKt.StackRootBlocks
                   : TerragruntTypeModelKt.TerragruntBlocksAndAttributes;
    }
    else {
      return;
    }

    List<LookupElement> rootLookups = new ArrayList<>();
    for (PropertyOrBlockType it : rootBlocks) {
      rootLookups.add(TfCompletionUtil.createPropertyOrBlockType(it));
    }
    result.withRelevanceSorter(HclRootElementsSorter).addAllElements(rootLookups);
  }

  private static PsiElementPattern.Capture<PsiElement> getRootBlockPattern(PsiFilePattern.Capture<HCLFile> filePattern) {
    return psiElement().withElementType(HCLTokenTypes.IDENTIFYING_LITERALS)
      .inFile(filePattern)
      .withParent(HCLPatterns.File)
      .andNot(org.intellij.terraform.hcl.psi.UtilKt.afterSiblingSkipping2(psiElement(), HCLPatterns.WhiteSpace,
                                                                           HCLPatterns.IdentifierOrStringLiteralOrSimple));
  }

  private static PsiElementPattern.Capture<PsiElement> getBlockHeaderPattern(PsiFilePattern.Capture<HCLFile> filePattern) {
    return psiElement().withElementType(HCLTokenTypes.IDENTIFYING_LITERALS)
      .inFile(filePattern)
      .withParent(psiElement().and(HCLPatterns.IdentifierOrStringLiteral)
                    .andNot(org.intellij.terraform.hcl.psi.UtilKt.afterSiblingSkipping2(psiElement(), HCLPatterns.WhiteSpace,
                                                                                         HCLPatterns.IdentifierOrStringLiteralOrSimple)))
      .withSuperParent(2, HCLPatterns.Block)
      .withSuperParent(3, HCLPatterns.File);
  }

  public void registerTo(CompletionContributor contributor, PsiFilePattern.Capture<HCLFile> filePattern) {
    contributor.extend(CompletionType.BASIC, getRootBlockPattern(filePattern), this);
    contributor.extend(CompletionType.BASIC, getBlockHeaderPattern(filePattern), this);
  }
}
