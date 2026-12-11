// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.spellchecker;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import consulo.language.Language;
import consulo.language.editor.inspection.SuppressionUtil;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.psi.PsiComment;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiLanguageInjectionHost;
import consulo.language.psi.PsiNameIdentifierOwner;
import consulo.language.psi.PsiWhiteSpace;
import consulo.language.spellcheker.SpellcheckingStrategy;
import consulo.language.spellcheker.tokenizer.Tokenizer;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.config.spellchecker.TfSpellcheckingUtil;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLHeredocContent;
import org.intellij.terraform.hcl.psi.HCLHeredocMarker;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.UtilKt;

@ExtensionImpl
public class HCLSpellcheckerStrategy extends SpellcheckingStrategy implements DumbAware {
  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }

  @Override
  @RequiredReadAction
  @SuppressWarnings("rawtypes")
  public Tokenizer getTokenizer(PsiElement element) {
    if (element == null) return EMPTY_TOKENIZER;

    // Logic for WhiteSpaces and Comments from SpellcheckingStrategy().getTokenizer()
    if (element instanceof PsiWhiteSpace) {
      return EMPTY_TOKENIZER;
    }
    if (element instanceof PsiComment) {
      if (SuppressionUtil.isSuppressionComment(element)) {
        return EMPTY_TOKENIZER;
      }
      if (element.getTextOffset() == 0 && element.getText().startsWith("#!")) {
        return EMPTY_TOKENIZER;
      }
      return myCommentTokenizer;
    }

    if (element instanceof PsiLanguageInjectionHost &&
        InjectedLanguageManager.getInstance(element.getProject()).getInjectedPsiFiles(element) != null) {
      return EMPTY_TOKENIZER;
    }
    PsiElement parent = element.getParent();
    if (parent instanceof HCLBlock block && (element instanceof HCLIdentifier || element instanceof HCLStringLiteral)) {
      if (TfPsiPatterns.RootBlockForHCLFiles.accepts(block)) {
        // may change a last name element in some block types, otherwise name elements are predefined, no sense to report them as typos
        String type = UtilKt.getNameElementUnquoted(block, 0);
        if (element == block.getNameIdentifier() && TfSpellcheckingUtil.RootBlocksWithChangeableName.contains(type)) {
          return element instanceof HCLStringLiteral ? TfSpellcheckingUtil.StringLiteralTokenizer : TEXT_TOKENIZER;
        }
      }
    }
    if (element instanceof HCLStringLiteral) {
      return TfPsiPatterns.DescriptionProperty.accepts(parent) ? TfSpellcheckingUtil.StringLiteralTokenizer : EMPTY_TOKENIZER;
    }
    if (element instanceof HCLHeredocContent) {
      return TfSpellcheckingUtil.HeredocContentTokenizer;
    }
    if (element instanceof HCLHeredocMarker) {
      return TEXT_TOKENIZER;
    }
    if (element instanceof PsiNameIdentifierOwner) {
      return EMPTY_TOKENIZER;
    }
    return EMPTY_TOKENIZER;
  }

  @Override
  public boolean isMyContext(PsiElement element) {
    return element.getContainingFile() instanceof HCLFile;
  }
}
