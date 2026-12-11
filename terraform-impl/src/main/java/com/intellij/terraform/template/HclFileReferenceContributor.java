// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.pattern.PatternCondition;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.psi.PsiReferenceContributor;
import consulo.language.psi.PsiReferenceRegistrar;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLMethodCallExpression;
import org.intellij.terraform.hcl.psi.HCLParameterList;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.jspecify.annotations.Nullable;

import java.util.List;

@ExtensionImpl
public class HclFileReferenceContributor extends PsiReferenceContributor {
  private static final String HCL_TEMPLATEFILE_FUNCTION = "templatefile";

  private static final PsiElementPattern.Capture<HCLStringLiteral> templateFileArgumentPattern =
    PlatformPatterns.psiElement(HCLStringLiteral.class)
      .withSuperParent(1, HCLParameterList.class)
      .withSuperParent(2, HCLMethodCallExpression.class)
      .with(new PatternCondition<HCLStringLiteral>("isFirstTemplatefileFunctionParameter") {
        @Override
        public boolean accepts(HCLStringLiteral literal, @Nullable ProcessingContext context) {
          HCLParameterList parameterList = PsiTreeUtil.getParentOfType(literal, HCLParameterList.class);
          if (parameterList == null) return false;
          HCLMethodCallExpression functionCall = PsiTreeUtil.getParentOfType(literal, HCLMethodCallExpression.class);
          if (functionCall == null) return false;
          List<HCLExpression> elements = parameterList.getElements();
          return !elements.isEmpty() && elements.get(0) == literal
                 && functionCall.getMethod().textMatches(HCL_TEMPLATEFILE_FUNCTION);
        }
      });

  @Override
  public void registerReferenceProviders(PsiReferenceRegistrar registrar) {
    registrar.registerReferenceProvider(
      templateFileArgumentPattern,
      new HclFileReferenceProvider()
    );
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
