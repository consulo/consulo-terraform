// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.patterns;

import consulo.language.inject.InjectedLanguageManager;
import consulo.language.pattern.ElementPattern;
import consulo.language.pattern.PatternCondition;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern.Capture;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLForExpression;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.SelectExpression;
import org.intellij.terraform.hil.HILLanguage;
import org.intellij.terraform.hil.codeinsight.HilCompletionContributorKt;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

public final class HILPatterns {
  private static final PatternCondition<HCLElement> InVariableBlock = new PatternCondition<>("In Variable block") {
    @Override
    public boolean accepts(HCLElement t, @Nullable ProcessingContext context) {
      List<HCLBlock> parents = PsiTreeUtil.collectParents(t, HCLBlock.class, true, it -> false);
      if (parents.isEmpty()) return false;
      HCLBlock topmost = parents.get(parents.size() - 1);
      return TfPsiPatterns.VariableRootBlock.accepts(topmost);
    }
  };

  private static final PatternCondition<Identifier> NotBlockIdentifier = new PatternCondition<>("Not a Block Identifier") {
    @Override
    public boolean accepts(Identifier t, @Nullable ProcessingContext context) {
      return !(t.getParent() instanceof HCLBlock);
    }
  };

  public static final Capture<PsiElement> TfMethodPosition = getExpressionPattern(
    PlatformPatterns.psiElement(HCLElement.class)
      .inFile(TfPsiPatterns.TerraformConfigFile)
      .without(InVariableBlock)
      .andNot(PlatformPatterns.psiElement().inside(TfPsiPatterns.DependsOnPattern))
  );

  public static final Capture<PsiElement> VariableTypePosition = HilCompletionContributorKt.withLanguages(PlatformPatterns.psiElement(), HCLLanguage.INSTANCE)
    .withParent(PlatformPatterns.psiElement(HCLIdentifier.class).with(NotBlockIdentifier).with(InVariableBlock))
    .andNot(PlatformPatterns.psiElement().withSuperParent(2, SelectExpression.class));

  public static final Capture<PsiElement> ForEachIteratorPosition = HilCompletionContributorKt.withLanguages(PlatformPatterns.psiElement(), HILLanguage.INSTANCE, HCLLanguage.INSTANCE)
    .withParent(UtilKt.withHCLHost(PlatformPatterns.psiElement(Identifier.class),
                                   PlatformPatterns.psiElement(HCLElement.class).inside(TfPsiPatterns.DynamicBlock))
    );

  public static final Capture<SelectExpression<?>> IlseFromKnownScope =
    createExpressionPattern().with(expressionScopeCondition(TfCompletionUtil.Scopes.toArray(String[]::new)));
  public static final Capture<SelectExpression<?>> IlseNotFromKnownScope =
    createExpressionPattern().without(expressionScopeCondition(TfCompletionUtil.Scopes.toArray(String[]::new)));

  public static final Capture<SelectExpression<?>> IlseFromDataScope = createExpressionPattern()
    .with(expressionScopeCondition(Constants.HCL_DATASOURCE_IDENTIFIER));
  public static final Capture<SelectExpression<?>> IlseDataSource =
    createChainedExpressionPattern("Data source expression", IlseFromDataScope);

  public static final Capture<SelectExpression<?>> IlseFromEphemeralScope = createExpressionPattern()
    .with(expressionScopeCondition(Constants.HCL_EPHEMERAL_IDENTIFIER));
  public static final Capture<SelectExpression<?>> IlseEphemeralResource =
    createChainedExpressionPattern("Ephemeral expression", IlseFromEphemeralScope);

  public static final PatternCondition<PsiElement> InTerraformFile = new PatternCondition<>("In Terraform file") {
    @Override
    public boolean accepts(PsiElement t, @Nullable ProcessingContext context) {
      PsiFile file = InjectedLanguageManager.getInstance(t.getProject()).getTopLevelFile(t);
      return file != null && file.getFileType() instanceof TerraformFileType;
    }
  };

  public static final Capture<SelectExpression<?>> IlseFromActionScope = createExpressionPattern()
    .with(expressionScopeCondition(Constants.HCL_ACTION_IDENTIFIER));
  public static final Capture<SelectExpression<?>> IlseAction =
    createChainedExpressionPattern("Action expression", IlseFromActionScope).with(InTerraformFile);

  public static final Capture<PsiElement> InsideForExpressionBody = PlatformPatterns.psiElement()
    .withParent(UtilKt.withHCLHost(PlatformPatterns.psiElement(BaseExpression.class),
                                   PlatformPatterns.psiElement()
                                     .inside(false, PlatformPatterns.psiElement(HCLForExpression.class))));

  public static final PatternCondition<PsiElement> IsSeFromCondition = new PatternCondition<>("IsSelectFrom") {
    @Override
    public boolean accepts(PsiElement t, @Nullable ProcessingContext context) {
      if (!(t.getParent() instanceof SelectExpression<?> parent)) return false;
      return parent.getFrom() == t;
    }
  };

  private HILPatterns() {
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  public static Capture<SelectExpression<?>> createExpressionPattern() {
    return (Capture<SelectExpression<?>>)(Capture)PlatformPatterns.psiElement(SelectExpression.class);
  }

  public static PatternCondition<SelectExpression<?>> expressionScopeCondition(String... scopes) {
    List<String> scopeList = Arrays.asList(scopes);
    return new PatternCondition<>("Expression scope:" + Arrays.toString(scopes)) {
      @Override
      public boolean accepts(SelectExpression<?> t, ProcessingContext context) {
        BaseExpression from = t.getFrom();
        return from instanceof Identifier identifier && scopeList.contains(identifier.getName());
      }
    };
  }

  private static Capture<SelectExpression<?>> createChainedExpressionPattern(String debugName, Capture<SelectExpression<?>> fromPattern) {
    return createExpressionPattern().with(new PatternCondition<SelectExpression<?>>(debugName) {
      @Override
      public boolean accepts(SelectExpression<?> t, ProcessingContext context) {
        if (!(t.getFrom() instanceof SelectExpression<?> from)) return false;
        return fromPattern.accepts(from);
      }
    });
  }

  public static Capture<PsiElement> getExpressionPattern(ElementPattern<HCLElement> hclHostPattern) {
    return HilCompletionContributorKt.withLanguages(PlatformPatterns.psiElement(), HILLanguage.INSTANCE, HCLLanguage.INSTANCE)
      .withParent(UtilKt.withHCLHost(PlatformPatterns.psiElement(Identifier.class)
                                       .with(NotBlockIdentifier),
                                     hclHostPattern)
      ).andNot(PlatformPatterns.psiElement().withSuperParent(2, SelectExpression.class));
  }
}
