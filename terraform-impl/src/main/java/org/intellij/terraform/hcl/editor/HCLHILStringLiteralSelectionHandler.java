// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.editor;

import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.document.util.TextRange;
import consulo.language.ast.IElementType;
import consulo.language.editor.action.ExtendWordSelectionHandlerBase;
import consulo.language.editor.action.SelectWordUtil;
import consulo.language.lexer.StringLiteralLexer;
import consulo.language.psi.ElementManipulators;
import consulo.language.psi.PsiElement;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hil.HILElementTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@ExtensionImpl
public class HCLHILStringLiteralSelectionHandler extends ExtendWordSelectionHandlerBase {
  @Override
  public boolean canSelect(PsiElement e) {
    IElementType type = e.getNode().getElementType();
    return type == HCLElementTypes.SINGLE_QUOTED_STRING
           || type == HCLElementTypes.DOUBLE_QUOTED_STRING
           || type == HILElementTypes.DOUBLE_QUOTED_STRING;
  }

  @Override
  public List<TextRange> select(PsiElement e, CharSequence editorText, int cursorOffset, Editor editor) {
    IElementType type = e.getNode().getElementType();
    // Should be the same as in `canSelect`
    char quoteChar;
    if (type == HCLElementTypes.SINGLE_QUOTED_STRING) quoteChar = '\'';
    else if (type == HCLElementTypes.DOUBLE_QUOTED_STRING) quoteChar = '\"';
    else if (type == HILElementTypes.DOUBLE_QUOTED_STRING) quoteChar = '\"';
    else return List.of();

    StringLiteralLexer lexer = new StringLiteralLexer(quoteChar, type, false, "/", false, false);
    List<TextRange> result = new ArrayList<>();
    SelectWordUtil.addWordHonoringEscapeSequences(editorText, e.getTextRange(), cursorOffset, lexer, result);

    PsiElement parent = Objects.requireNonNull(e.getParent());
    result.add(ElementManipulators.getValueTextRange(parent).shiftRight(parent.getTextOffset()));
    return result;
  }
}
