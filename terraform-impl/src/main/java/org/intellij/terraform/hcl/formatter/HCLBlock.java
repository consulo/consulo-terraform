// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.formatter;

import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.language.ast.IFileElementType;
import consulo.language.ast.TokenSet;
import consulo.language.ast.TokenType;
import consulo.language.codeStyle.AbstractBlock;
import consulo.language.codeStyle.Alignment;
import consulo.language.codeStyle.Block;
import consulo.language.codeStyle.ChildAttributes;
import consulo.language.codeStyle.Indent;
import consulo.language.codeStyle.Spacing;
import consulo.language.codeStyle.SpacingBuilder;
import consulo.language.codeStyle.Wrap;
import consulo.language.codeStyle.WrapType;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.psi.PsiComment;
import consulo.language.psi.PsiElement;
import consulo.util.lang.CharArrayUtil;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static org.intellij.terraform.hcl.HCLElementTypes.*;
import java.util.Objects;

public class HCLBlock extends AbstractBlock {
  private static final TokenSet OPEN_BRACES = TokenSet.create(L_CURLY, L_BRACKET);
  private static final TokenSet CLOSE_BRACES = TokenSet.create(R_CURLY, R_BRACKET);
  private static final TokenSet ALL_BRACES = TokenSet.orSet(OPEN_BRACES, CLOSE_BRACES);
  private static final TokenSet PARENS = TokenSet.create(L_PAREN, R_PAREN);

  private final @Nullable HCLBlock parent;
  private final SpacingBuilder spacingBuilder;
  private final Indent _indent;
  private final CodeStyleValues settings;
  private final @Nullable Alignment valueAlignment;
  private final @Nullable Wrap myChildWrap;

  public HCLBlock(@Nullable HCLBlock parent,
                  ASTNode node,
                  @Nullable Wrap wrap,
                  @Nullable Alignment alignment,
                  SpacingBuilder spacingBuilder,
                  Indent _indent,
                  CodeStyleValues settings) {
    this(parent, node, wrap, alignment, spacingBuilder, _indent, settings, null);
  }

  public HCLBlock(@Nullable HCLBlock parent,
                  ASTNode node,
                  @Nullable Wrap wrap,
                  @Nullable Alignment alignment,
                  SpacingBuilder spacingBuilder,
                  Indent _indent,
                  CodeStyleValues settings,
                  @Nullable Alignment valueAlignment) {
    super(node, wrap, alignment);
    this.parent = parent;
    this.spacingBuilder = spacingBuilder;
    this._indent = _indent;
    this.settings = settings;
    this.valueAlignment = valueAlignment;

    IElementType type = node.getElementType();
    if (type == BLOCK_OBJECT) {
      myChildWrap = Wrap.createWrap(settings.get(HclCodeStyle.OBJECT_WRAPPING), true);
    }
    else if (type == OBJECT || type == CONDITIONAL_EXPRESSION) {
      myChildWrap = Wrap.createWrap(settings.get(HclCodeStyle.OBJECT_WRAPPING), true);
    }
    else if (type == ARRAY || type == FOR_ARRAY_EXPRESSION || type == FOR_OBJECT_EXPRESSION) {
      myChildWrap = Wrap.createWrap(settings.get(HclCodeStyle.ARRAY_WRAPPING), true);
    }
    else {
      myChildWrap = null;
    }
  }

  public @Nullable HCLBlock getParent() {
    return parent;
  }

  public CodeStyleValues getSettings() {
    return settings;
  }

  private boolean isAligned(PropertyAlignment alignment) {
    return settings.get(HclCodeStyle.PROPERTY_ALIGNMENT) == alignment;
  }

  @Override
  protected List<Block> buildChildren() {
    ASTNode[] children = myNode.getChildren(null);
    if (children.length == 0) return EMPTY;
    Alignment propertyValueAlignment =
      isAligned(PropertyAlignment.DO_NOT_ALIGN) ? null
      : isElementType(getNode(), OBJECT, BLOCK_OBJECT) || isFile(getNode()) ? Alignment.createAlignment(true)
      : null;


    if (propertyValueAlignment == null) {
      List<Block> result = new ArrayList<>();
      for (ASTNode it : children) {
        if (!isWhitespaceOrEmpty(it)) result.add(makeSubBlock(it, null));
      }
      return result;
    }

    List<Block> result = new ArrayList<>();
    for (ASTNode it : children) {
      HCLBlock ret = isWhitespaceOrEmpty(it) ? null : makeSubBlock(it, propertyValueAlignment);

      // readjust PVA if needed
      if (it.textContains('\n')) {
        if (it.getElementType() == TokenType.WHITE_SPACE) {
          if (isHasTwoOrMoreLineSeparators(it)) {
            propertyValueAlignment = Alignment.createAlignment(true);
          }
        }
        else if (isElementType(it, PROPERTY) && isElementType(it.getLastChildNode(), HEREDOC_LITERAL)) {
          // That's fine, heredocs are ignored in such context
        }
        else {
          propertyValueAlignment = Alignment.createAlignment(true);
        }
      }

      if (ret != null) result.add(ret);
    }
    return result;
  }

  private HCLBlock makeSubBlock(ASTNode childNode, @Nullable Alignment propertyValueAlignment) {
    Indent indent = Indent.getNoneIndent();
    Alignment alignment = null;
    Wrap wrap = null;

    if (isElementType(myNode, HCLTokenTypes.HCL_CONTAINERS)) {
      assert myChildWrap != null : "myChildWrap should not be null for container, " + myNode.getElementType();

      if (isElementType(childNode, COMMA)) {
        wrap = Wrap.createWrap(WrapType.NONE, true);
      }
      else if (!isElementType(childNode, ALL_BRACES)) {
        wrap = myChildWrap;
        indent = Indent.getNormalIndent();
      }
      else if (isElementType(childNode, OPEN_BRACES)) {
        if (HCLPsiUtil.isPropertyValue(Objects.requireNonNull(myNode.getPsi())) && isAligned(PropertyAlignment.ON_VALUE)) {
          // WEB-13587 Align compound values on opening brace/bracket, not the whole block
          assert valueAlignment != null;
          alignment = valueAlignment;
        }
      }
    }
    else if (isElementType(myNode, PROPERTY)) {
      // Handle properties alignment
      // IDEA-305835 - Align all properties except objects and next properties which is documented
      Alignment pva = valueAlignment;
      if (isElementType(childNode, EQUALS) && isAligned(PropertyAlignment.ON_EQUALS) &&
          needToAlignProperty()
      ) {
        assert pva != null : "Expected not null PVA, node " + getNode().getElementType() + ", parent " +
                             (parent != null ? parent.getNode().getElementType() : null);
        alignment = pva;
      }
      else if (HCLPsiUtil.isPropertyValue(Objects.requireNonNull(childNode.getPsi())) && isAligned(PropertyAlignment.ON_VALUE)) {
        assert pva != null : "Expected not null PVA, node " + getNode().getElementType() + ", parent " +
                             (parent != null ? parent.getNode().getElementType() : null);
        if (!isElementType(childNode, HCLTokenTypes.HCL_CONTAINERS)) {
          // WEB-13587 Align compound values on opening brace/bracket, not the whole block
          alignment = pva;
        }
      }
    }
    else if (isElementType(myNode, PARAMETER_LIST)) {
      if (!isElementType(childNode, PARENS)) {
        indent = Indent.getNormalIndent();
      }
    }
    else if (isElementType(myNode, HEREDOC_LITERAL)) {
      if (this.getTextRange().equals(myNode.getTextRange())) {
        if (isElementType(childNode, HEREDOC_CONTENT, HEREDOC_MARKER, HD_LINE, HD_MARKER)) {
          wrap = Wrap.createWrap(WrapType.NONE, false);
          indent = Indent.getAbsoluteNoneIndent();
        }
        else if (isElementType(childNode, HD_START)) {
          wrap = Wrap.createWrap(WrapType.NONE, false);
          indent = Indent.getNoneIndent();
        }
      }
    }
    return new HCLBlock(this, childNode, wrap, alignment, spacingBuilder, indent, settings,
                        propertyValueAlignment != null ? propertyValueAlignment : valueAlignment);
  }

  @Override
  public ChildAttributes getChildAttributes(int newChildIndex) {
    return new ChildAttributes(getChildIndent(), getFirstChildAlignment(newChildIndex));
  }

  @Override
  protected @Nullable Indent getChildIndent() {
    if (isElementType(myNode, HEREDOC_LITERAL, HEREDOC_MARKER, HEREDOC_CONTENT, HD_MARKER, HD_LINE, HD_START)) {
      return Indent.getAbsoluteNoneIndent();
    }
    if (isElementType(myNode, OBJECT, BLOCK_OBJECT)) {
      return Indent.getNormalIndent();
    }
    if (isElementType(myNode, ARRAY)) {
      return Indent.getNormalIndent();
    }
    if (isElementType(myNode, PARAMETER_LIST)) {
      return Indent.getNormalIndent();
    }
    if (isFile(myNode)) {
      return Indent.getNoneIndent();
    }
    return null;
  }

  private @Nullable Alignment getFirstChildAlignment(int newChildIndex) {
    if (isElementType(myNode, OBJECT) || isFile(myNode)) {
      return null;
    }
    if (isElementType(myNode, PROPERTY)) {
      if (newChildIndex == 1 && isAligned(PropertyAlignment.ON_EQUALS)) {
        // equals
        return valueAlignment;
      }
      if (newChildIndex == 2 && isAligned(PropertyAlignment.ON_VALUE)) {
        // Property value
        return valueAlignment;
      }
    }
    return null;
  }

  @Override
  public Indent getIndent() {
    return _indent;
  }

  @Override
  public boolean isLeaf() {
    if (isElementType(myNode, HEREDOC_CONTENT, HEREDOC_MARKER, HD_LINE, HD_MARKER)) return true;
    return myNode.getFirstChildNode() == null;
  }

  @Override
  public @Nullable Spacing getSpacing(@Nullable Block child1, Block child2) {
    return spacingBuilder.getSpacing(this, child1, child2);
  }

  private boolean needToAlignProperty() {
    return !isNextPropertyDocumented() && !isElementType(myNode.getLastChildNode(), OBJECT, METHOD_CALL_EXPRESSION, ARRAY);
  }

  private boolean isNextPropertyDocumented() {
    PsiElement nextSibling = HCLPsiUtil.getNextSiblingNonWhiteSpace(Objects.requireNonNull(myNode.getPsi()));
    if (!(nextSibling instanceof PsiComment)) return false;
    PsiElement afterComment = HCLPsiUtil.getNextSiblingNonWhiteSpace(nextSibling);
    return afterComment != null && afterComment.getNode().getElementType() == PROPERTY;
  }

  private static boolean isHasTwoOrMoreLineSeparators(ASTNode node) {
    int first = indexOf(node.getChars(), '\n', 0);
    return first != -1 && indexOf(node.getChars(), '\n', first + 1) != -1;
  }

  private static int indexOf(CharSequence charSequence, char c, int start) {
    int len = charSequence.length();
    if (len > 5) {
      char[] chars = CharArrayUtil.fromSequenceWithoutCopying(charSequence);
      if (chars != null) {
        for (int i = start; i < chars.length; i++) {
          if (chars[i] == c) return i;
        }
        return -1;
      }
    }
    for (int i = start; i < len; i++) {
      if (c == charSequence.charAt(i)) return i;
    }
    return -1;
  }

  private static boolean isElementType(@Nullable ASTNode node, TokenSet set) {
    if (node == null) return false;
    return set.contains(node.getElementType());
  }

  private static boolean isElementType(@Nullable ASTNode node, IElementType... types) {
    if (node == null) return false;
    IElementType elementType = node.getElementType();
    for (IElementType type : types) {
      if (type == elementType) return true;
    }
    return false;
  }

  private static boolean isFile(ASTNode node) {
    return node.getElementType() instanceof IFileElementType;
  }

  private static boolean isWhitespaceOrEmpty(ASTNode node) {
    return node.getElementType() == TokenType.WHITE_SPACE || node.getTextLength() == 0;
  }
}
