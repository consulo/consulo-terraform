// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.codeinsight.hint;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.ExpressionTypeProvider;
import consulo.language.psi.PsiElement;
import consulo.language.psi.SyntaxTraverser;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hcl.psi.common.MethodCallExpression;
import org.intellij.terraform.hcl.psi.common.ParameterList;
import org.intellij.terraform.hcl.psi.common.UnaryExpression;

import java.util.List;

@ExtensionImpl(id = "hcl2")
public class HCL2TypeProvider extends ExpressionTypeProvider<BaseExpression> {
  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }

  @Override
  public String getInformationHint(BaseExpression element) {
    HclType type = ExtensionsKt.getType(element);
    String text = type != null ? type.toString() : "<unknown>";
    return StringUtil.escapeXmlEntities(text);
  }

  @Override
  public List<BaseExpression> getExpressionsAt(PsiElement elementAt) {
    return SyntaxTraverser.psiApi().parents(elementAt)
      .filter(BaseExpression.class)
      .filter(this::isLargestNonTrivialExpression)
      .toList();
  }

  @Override
  public String getErrorHint() {
    return "No expression found";
  }

  private boolean isLargestNonTrivialExpression(BaseExpression e) {
    PsiElement p = e.getParent();
    if (p instanceof UnaryExpression<?>) return false;
    if (p instanceof MethodCallExpression<?> call && call.getCallee() == e) return false;
    if (p instanceof ParameterList<?>) return false;
    if (p instanceof HCLBlock) return false;
    if (HCLPsiUtil.isPartOfPropertyKey(e)) return false;
    return true;
  }
}
