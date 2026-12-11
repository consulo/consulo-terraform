// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.codeinsight;

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionProvider;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.config.model.TfFunction;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.common.BaseExpression;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public abstract class HilExpressionCompletionProvider implements CompletionProvider {
  public abstract PsiElementPattern.Capture<PsiElement> getExpressionPosition();

  public void registerTo(CompletionContributor contributor) {
    contributor.extend(CompletionType.BASIC, getExpressionPosition(), this);
  }

  @Override
  public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
    if (!(parameters.getPosition().getParent() instanceof BaseExpression expression)) return;

    HCLProperty property = PsiTreeUtil.getParentOfType(expression, HCLProperty.class, false, HCLBlock.class);
    if (property != null && Objects.equals(property.getNameIdentifier(), expression)) return;

    // Add all Terraform functions by default
    TfTypeModel model = TypeModelProvider.getModel(expression);
    List<LookupElement> functions = new ArrayList<>();
    for (TfFunction function : model.getFunctions()) {
      functions.add(TfCompletionUtil.createFunction(function));
    }
    result.addAllElements(functions);

    addAdditionalCompletions(expression, result);
  }

  public void addAdditionalCompletions(PsiElement expression, CompletionResultSet result) {
  }
}
