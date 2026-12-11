// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.codeinsight;

import consulo.codeEditor.Editor;
import consulo.document.Document;
import consulo.document.util.TextRange;
import consulo.language.editor.inspection.LocalQuickFixAndIntentionActionOnPsiElement;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.logging.Logger;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.impl.HCLStringLiteralMixin;
import org.jspecify.annotations.Nullable;
import java.util.Objects;

public class AddClosingQuoteQuickFix extends LocalQuickFixAndIntentionActionOnPsiElement {
  private static final Logger LOG = Logger.getInstance(AddClosingQuoteQuickFix.class);

  public AddClosingQuoteQuickFix(HCLStringLiteral element) {
    super(element);
  }

  @Override
  public LocalizeValue getText() {
    return HCLLocalize.hclLiteralInspectionAddClosingQuoteQuickFixText();
  }

  @Override
  public void invoke(Project project, PsiFile file, @Nullable Editor editor, PsiElement startElement, PsiElement endElement) {
    if (!(startElement instanceof HCLStringLiteral element)) return;
    String rawText = element.getText();
    if (!(element instanceof HCLStringLiteralMixin)) {
      LOG.error("Quick fix was applied to unexpected element", rawText, Objects.requireNonNull(element.getParent()).getText());
      return;
    }
    if (rawText.isEmpty()) {
      LOG.error("Quick fix was applied to empty string element", rawText, Objects.requireNonNull(element.getParent()).getText());
      return;
    }
    String content = HCLPsiUtil.stripQuotes(rawText);
    char quote = element.getQuoteSymbol();
    Document document = PsiDocumentManager.getInstance(project).getDocument(Objects.requireNonNull(element.getContainingFile()));
    if (document == null) return;
    TextRange textRange = element.getTextRange();
    document.replaceString(textRange.getStartOffset(), textRange.getEndOffset(), quote + content + quote);
  }
}
