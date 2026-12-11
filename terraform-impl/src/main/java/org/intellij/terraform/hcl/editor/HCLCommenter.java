// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.editor;

import consulo.annotation.component.ExtensionImpl;
import consulo.document.Document;
import consulo.document.util.TextRange;
import consulo.language.CodeDocumentationAwareCommenter;
import consulo.language.IndentedCommenter;
import consulo.language.Language;
import consulo.language.SelfManagingCommenter;
import consulo.language.ast.IElementType;
import consulo.language.codeStyle.CodeStyle;
import consulo.language.psi.PsiComment;
import consulo.language.psi.PsiFile;
import consulo.util.lang.CharArrayUtil;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.formatter.HclCodeStyleSettings;
import org.intellij.terraform.hcl.formatter.LineCommenterPrefix;
import org.jspecify.annotations.Nullable;

import java.util.List;

@ExtensionImpl
public class HCLCommenter implements CodeDocumentationAwareCommenter, SelfManagingCommenter<HCLCommenterDataHolder>, IndentedCommenter {
  private static final String BLOCK_COMMENT_PREFIX = "/*";
  private static final String BLOCK_COMMENT_SUFFIX = "*/";
  private static final String LINE_POUND_COMMENT = LineCommenterPrefix.POUND_SIGN.getPrefix();
  private static final String LINE_DOUBLE_SLASH_COMMENT = LineCommenterPrefix.DOUBLE_SLASHES.getPrefix();

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }

  @Override
  public String getLineCommentPrefix() {
    return LINE_POUND_COMMENT;
  }

  public List<String> getLineCommentPrefixes() {
    return List.of(LINE_POUND_COMMENT, LINE_DOUBLE_SLASH_COMMENT);
  }

  @Override
  public String getBlockCommentPrefix() {
    return BLOCK_COMMENT_PREFIX;
  }

  @Override
  public String getBlockCommentSuffix() {
    return BLOCK_COMMENT_SUFFIX;
  }

  @Override
  public @Nullable String getCommentedBlockCommentPrefix() {
    return null;
  }

  @Override
  public @Nullable String getCommentedBlockCommentSuffix() {
    return null;
  }

  @Override
  public @Nullable IElementType getLineCommentTokenType() {
    return HCLElementTypes.LINE_HASH_COMMENT;
  }

  public List<IElementType> getLineCommentTokenTypes() {
    return List.of(HCLElementTypes.LINE_HASH_COMMENT, HCLElementTypes.LINE_C_COMMENT);
  }

  @Override
  public @Nullable IElementType getBlockCommentTokenType() {
    return HCLElementTypes.BLOCK_COMMENT;
  }

  @Override
  public @Nullable IElementType getDocumentationCommentTokenType() {
    return null;
  }

  @Override
  public @Nullable String getDocumentationCommentPrefix() {
    return null;
  }

  @Override
  public @Nullable String getDocumentationCommentLinePrefix() {
    return null;
  }

  @Override
  public @Nullable String getDocumentationCommentSuffix() {
    return null;
  }

  @Override
  public boolean isDocumentationComment(PsiComment element) {
    return false;
  }

  @Override
  public HCLCommenterDataHolder createLineCommentingState(int startLine, int endLine, Document document, PsiFile file) {
    return new HCLCommenterDataHolder(file);
  }

  @Override
  public HCLCommenterDataHolder createBlockCommentingState(int selectionStart, int selectionEnd, Document document, PsiFile file) {
    return new HCLCommenterDataHolder(file);
  }

  @Override
  public TextRange insertBlockComment(int startOffset, int endOffset, Document document, @Nullable HCLCommenterDataHolder data) {
    document.insertString(startOffset, BLOCK_COMMENT_PREFIX);
    document.insertString(endOffset + BLOCK_COMMENT_PREFIX.length(), BLOCK_COMMENT_SUFFIX);
    return new TextRange(startOffset, endOffset + BLOCK_COMMENT_PREFIX.length() + BLOCK_COMMENT_SUFFIX.length());
  }

  @Override
  public void uncommentBlockComment(int startOffset, int endOffset, Document document, @Nullable HCLCommenterDataHolder data) {
    document.deleteString(endOffset - BLOCK_COMMENT_SUFFIX.length(), endOffset);
    document.deleteString(startOffset, startOffset + BLOCK_COMMENT_PREFIX.length());
  }

  @Override
  public String getBlockCommentSuffix(int selectionEnd, Document document, HCLCommenterDataHolder data) {
    return getBlockCommentSuffix();
  }

  @Override
  public String getBlockCommentPrefix(int selectionStart, Document document, HCLCommenterDataHolder data) {
    return getBlockCommentPrefix();
  }

  @Override
  public @Nullable TextRange getBlockCommentRange(int selectionStart, int selectionEnd, Document document, HCLCommenterDataHolder data) {
    CharSequence sequence = document.getCharsSequence();
    selectionStart = CharArrayUtil.shiftForward(sequence, selectionStart, " \t\n");
    selectionEnd = CharArrayUtil.shiftBackward(sequence, selectionEnd - 1, " \t\n") + 1;

    if (selectionEnd < selectionStart) {
      selectionEnd = selectionStart;
    }

    if (CharArrayUtil.regionMatches(sequence, selectionEnd - BLOCK_COMMENT_SUFFIX.length(), BLOCK_COMMENT_SUFFIX) &&
        CharArrayUtil.regionMatches(sequence, selectionStart, BLOCK_COMMENT_PREFIX)) {
      return new TextRange(selectionStart, selectionEnd);
    }
    return null;
  }

  @Override
  public String getCommentPrefix(int line, Document document, HCLCommenterDataHolder data) {
    return getLineCommentPrefix();
  }

  @Override
  public boolean isLineCommented(int line, int offset, Document document, HCLCommenterDataHolder data) {
    return isPoundSignComment(offset, document) || isDoubleSlashesComment(offset, document);
  }

  @Override
  public void uncommentLine(int line, int offset, Document document, HCLCommenterDataHolder data) {
    if (isLineCommented(line, offset, document, data)) {
      int lengthOfComment = isPoundSignComment(offset, document) ? LINE_POUND_COMMENT.length() : LINE_DOUBLE_SLASH_COMMENT.length();
      boolean hasSpace = CharArrayUtil.regionMatches(document.getCharsSequence(), offset + lengthOfComment, " ");
      document.deleteString(offset, offset + lengthOfComment + (hasSpace ? 1 : 0));
    }
  }

  @Override
  public void commentLine(int line, int offset, Document document, HCLCommenterDataHolder data) {
    document.insertString(offset, lineCommentPrefix(data));
  }

  @Override
  public Boolean forceIndentedLineComment() {
    return true;
  }

  private static boolean isPoundSignComment(int offset, Document document) {
    return CharArrayUtil.regionMatches(document.getCharsSequence(), offset, LINE_POUND_COMMENT);
  }

  private static boolean isDoubleSlashesComment(int offset, Document document) {
    return CharArrayUtil.regionMatches(document.getCharsSequence(), offset, LINE_DOUBLE_SLASH_COMMENT);
  }

  private static String lineCommentPrefix(HCLCommenterDataHolder data) {
    PsiFile file = data.getPsiFile();
    if (file == null) return LINE_POUND_COMMENT + " ";
    HclCodeStyleSettings settings = CodeStyle.getCustomSettings(file, HclCodeStyleSettings.class);
    LineCommenterPrefix lineCommenterChar = LineCommenterPrefix.POUND_SIGN;
    for (LineCommenterPrefix prefix : LineCommenterPrefix.values()) {
      if (prefix == settings.LINE_COMMENTER_CHARACTER) {
        lineCommenterChar = prefix;
        break;
      }
    }
    return lineCommenterChar.getPrefix() + " ";
  }
}
