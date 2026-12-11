// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.codeinsight;

import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.codeinsight.TfConfigCompletionContributor;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.SelectExpression;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;

public final class ForEachIteratorCompletionProvider extends TfConfigCompletionContributor.TfCompletionProvider {
  public static final ForEachIteratorCompletionProvider INSTANCE = new ForEachIteratorCompletionProvider();

  private ForEachIteratorCompletionProvider() {
  }

  @Override
  public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
    if (!(parameters.getPosition().getParent() instanceof Identifier id)) return;
    HCLElement host = ILExpressionBaseKt.getHCLHost(id);
    if (host == null) return;

    PsiElement parent = id.getParent();
    if (parent instanceof SelectExpression<?> select) {
      if (select.getFrom() != id) return;
    }

    if (PsiTreeUtil.findFirstParent(host, it -> TfPsiPatterns.DynamicBlockContent.accepts(it)) == null) {
      // Either in 'content' or in 'labels'
      if (!(PsiTreeUtil.findFirstParent(host, it -> TfPsiPatterns.DynamicLabels.accepts(it)) instanceof HCLProperty labels)) return;
      if (!PsiTreeUtil.isAncestor(labels.getValue(), host, false)) return;
    }

    for (HCLBlock dynamic : PsiTreeUtil.collectParents(host, HCLBlock.class, true, it -> false)) {
      if (!TfPsiPatterns.DynamicBlock.accepts(dynamic)) continue;
      HCLObject object = dynamic.getObject();
      HCLProperty iteratorProperty = object != null ? object.findProperty("iterator") : null;
      HCLIdentifier iteratorPropertyValue =
        iteratorProperty != null && iteratorProperty.getValue() instanceof HCLIdentifier identifier ? identifier : null;
      String iterator = iteratorPropertyValue != null ? iteratorPropertyValue.getId() : dynamic.getName();
      result.addElement(LookupElementBuilder.create(iterator));
    }
  }
}
