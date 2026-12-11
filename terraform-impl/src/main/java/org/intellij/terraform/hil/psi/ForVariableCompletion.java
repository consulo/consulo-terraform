// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.psi.PsiElement;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.codeinsight.TfConfigCompletionContributor;
import org.intellij.terraform.hcl.psi.HCLForExpression;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.SelectExpression;

public final class ForVariableCompletion extends TfConfigCompletionContributor.TfCompletionProvider {
  public static final ForVariableCompletion INSTANCE = new ForVariableCompletion();

  private ForVariableCompletion() {
  }

  @Override
  public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
    if (!(parameters.getPosition().getParent() instanceof Identifier id)) return;
    PsiElement parent = id.getParent();
    if (parent instanceof SelectExpression<?> select) {
      if (select.getFrom() != id) return;
    }
    for (PsiElement element : ForVariableReferenceProvider2Kt.parentsWithInjection(id)) {
      if (!(element instanceof HCLForExpression forExpression)) continue;
      for (HCLIdentifier identifier : ForVariableReferenceProvider2Kt.getIdentifiers(forExpression.getIntro())) {
        String name = identifier.getName();
        if (name != null) {
          result.addElement(LookupElementBuilder.create(name));
        }
      }
    }
  }
}
