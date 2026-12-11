// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.codeinsight.hint;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.ExpressionTypeProvider;
import consulo.language.psi.PsiElement;
import consulo.language.psi.SyntaxTraverser;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLProperty;

import java.util.List;

@ExtensionImpl(order = "after hcl2")
public class HCLTypeProvider extends ExpressionTypeProvider<HCLElement> {
  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }

  @Override
  public String getInformationHint(HCLElement element) {
    String text;
    if (element instanceof HCLBlock block) {
      text = "block";
      HclType type = TfModelHelper.getBlockType(block);
      if (type != null) {
        text = type.getPresentableText();
      }
    }
    else if (element instanceof HCLProperty) {
      text = "property";
    }
    else {
      text = "<unknown>";
    }
    return StringUtil.escapeXmlEntities(text);
  }

  @Override
  public List<HCLElement> getExpressionsAt(PsiElement elementAt) {
    return SyntaxTraverser.psiApi().parents(elementAt)
      .filter(HCLElement.class)
      .filter(HCLTypeProvider::isSupportedExpression)
      .toList();
  }

  @Override
  public String getErrorHint() {
    return "No expression found";
  }

  private static boolean isSupportedExpression(HCLElement e) {
    return e instanceof HCLProperty || e instanceof HCLBlock;
  }
}
