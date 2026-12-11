// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.language.ast.ASTNode;
import consulo.language.impl.DebugUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiNamedElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.logging.Logger;
import consulo.navigation.ItemPresentation;
import consulo.ui.image.Image;
import consulo.util.collection.SmartList;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.Icons;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLBooleanLiteral;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLHeredocContent;
import org.intellij.terraform.hcl.psi.HCLHeredocLiteral;
import org.intellij.terraform.hcl.psi.HCLHeredocMarker;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLLiteral;
import org.intellij.terraform.hcl.psi.HCLNumberLiteral;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@NullMarked
public final class HCLPsiImplUtils {
  private static final Logger LOG = Logger.getInstance(HCLPsiImplUtils.class);

  private HCLPsiImplUtils() {
  }

  public static String getName(HCLProperty property) {
    HCLExpression identifier = property.getNameElement();
    if (identifier instanceof HCLStringLiteral literal) return literal.getValue();
    if (identifier instanceof HCLIdentifier id) return id.getId();
    return StringUtil.unescapeStringCharacters(identifier.getText());
  }

  public static String getName(HCLBlock block) {
    PsiElement identifier = block.getNameIdentifier();
    if (identifier == null) return getFullName(block);
    if (identifier instanceof HCLStringLiteral literal) return literal.getValue();
    if (identifier instanceof HCLIdentifier id) return id.getId();
    return identifier.getText();
  }

  public static String getFullName(HCLBlock block) {
    HCLElement[] elements = block.getNameElements();
    StringBuilder sb = new StringBuilder();
    for (HCLElement element : elements) {
      sb.append(StringUtil.unescapeStringCharacters(HCLPsiUtil.stripQuotes(element.getText()))).append(' ');
    }
    return sb.toString().trim();
  }

  public static String getName(HCLHeredocMarker marker) {
    return Objects.requireNonNull(marker.getFirstChild()).getText();
  }

  public static HCLExpression getNameElement(HCLProperty property) {
    PsiElement firstChild = property.getFirstChild();
    assert firstChild instanceof HCLExpression : "Excepted expression, got " + (firstChild != null ? firstChild.getClass().getName() : null);
    return (HCLExpression)firstChild;
  }

  public static HCLElement[] getNameElements(HCLBlock block) {
    List<HCLElement> result = null;
    PsiElement child = block.getFirstChild();
    while (child != null) {
      if (child instanceof HCLIdentifier || child instanceof HCLStringLiteral) {
        if (result == null) result = new SmartList<>();
        //noinspection unchecked
        result.add((HCLElement)child);
      }
      child = child.getNextSibling();
    }
    return result != null ? result.toArray(new HCLElement[0]) : new HCLElement[0];
  }

  public static @Nullable HCLExpression getValue(HCLProperty property) {
    return PsiTreeUtil.getNextSiblingOfType(getNameElement(property), HCLExpression.class);
  }

  public static @Nullable HCLObject getObject(HCLBlock block) {
    return PsiTreeUtil.getNextSiblingOfType(block.getFirstChild(), HCLObject.class);
  }

  public static boolean isQuotedString(HCLLiteral literal) {
    return literal.getNode().findChildByType(HCLTokenTypes.STRING_LITERALS) != null;
  }

  public static class AbstractItemPresentation implements ItemPresentation {
    private final HCLElement element;

    public AbstractItemPresentation(HCLElement element) {
      this.element = element;
    }

    public HCLElement getElement() {
      return element;
    }

    @Override
    public LocalizeValue getPresentableText() {
      if (element instanceof PsiNamedElement namedElement) {
        return LocalizeValue.ofNullable(namedElement.getName());
      }
      return LocalizeValue.empty();
    }

    @Override
    public @Nullable String getLocationString() {
      // TODO: Implement
      if (true) return null;
      if (element.getParent() instanceof HCLFile) {
        return Objects.requireNonNull(Objects.requireNonNull(element.getContainingFile()).getContainingDirectory()).getName();
      }
      else if (element.getParent() instanceof HCLObject) {
        PsiElement pp = element.getParent().getParent();
        if (pp instanceof HCLBlock block) {
          return block.getFullName();
        }
        else if (pp instanceof PsiNamedElement namedElement) {
          return namedElement.getName();
        }
      }
      return null;
    }

    @Override
    public @Nullable Image getIcon() {
      return null;
    }
  }

  public static ItemPresentation getPresentation(HCLProperty property) {
    return new AbstractItemPresentation(property) {
      @Override
      public Image getIcon() {
        if (property.getValue() instanceof HCLArray) {
          return Icons.getArray();
        }
        if (property.getValue() instanceof HCLObject) {
          return Icons.getObject();
        }
        return Icons.getProperty();
      }
    };
  }

  public static ItemPresentation getPresentation(HCLBlock block) {
    return new AbstractItemPresentation(block) {
      @Override
      public LocalizeValue getPresentableText() {
        return LocalizeValue.of(block.getFullName());
      }

      @Override
      public Image getIcon() {
        if (block.getObject() instanceof HCLArray) {
          return Icons.getArray();
        }
        if (block.getObject() instanceof HCLObject) {
          return Icons.getObject();
        }
        return Icons.getProperty();
      }
    };
  }

  public static ItemPresentation getPresentation(HCLArray array) {
    return new AbstractItemPresentation(array) {
      @Override
      public LocalizeValue getPresentableText() {
        return LocalizeValue.of("hcl.array");
      }

      @Override
      public Image getIcon() {
        return Icons.getArray();
      }
    };
  }

  public static ItemPresentation getPresentation(HCLObject o) {
    return new AbstractItemPresentation(o) {
      @Override
      public LocalizeValue getPresentableText() {
        return LocalizeValue.of("hcl.object");
      }

      @Override
      public Image getIcon() {
        return Icons.getObject();
      }
    };
  }

  //  public static void delete(@NotNull HCLProperty property) {
  //    final ASTNode myNode = property.getNode();
  //    HCLPsiChangeUtils.removeCommaSeparatedFromList(myNode, myNode.getTreeParent());
  //  }

  public static @Nullable HCLProperty findProperty(HCLObject object, String name) {
    for (HCLProperty property : object.getPropertyList()) {
      if (property.getName().equals(name)) {
        return property;
      }
    }
    return null;
  }

  public static String getValue(HCLStringLiteral literal) {
    String stripQuotes = HCLPsiUtil.stripQuotes(literal.getText());
    boolean interpolations = UtilKt.isInHCLFileWithInterpolations(literal);
    StringBuilder out = new StringBuilder(stripQuotes.length());
    boolean decode = HCLStringLiteralTextEscaper.parseStringCharacters(stripQuotes, out, null, interpolations);
    if (decode) return out.toString();
    else return HCLQuoter.unquote(literal.getText(), interpolations, true); // TODO: Could be replaced with #getTextFragments?
  }

  public static char getQuoteSymbol(HCLStringLiteral literal) {
    return literal.getText().charAt(0);
  }

  public static String getValue(HCLHeredocLiteral literal) {
    Integer indentation = literal.getIndentation();
    return getValue(literal.getContent(), indentation != null ? indentation : 0);
  }

  public static boolean isIndented(HCLHeredocLiteral literal) {
    return literal.getMarkerStart().getText().startsWith("-");
  }

  public static @Nullable Integer getIndentation(HCLHeredocLiteral literal) {
    if (!isIndented(literal)) return null;
    HCLHeredocMarker markerEnd = literal.getMarkerEnd();
    if (markerEnd == null) return null;
    int indentation = HCLPsiImplUtilsKt.getIndentation(markerEnd.getText());
    Integer contentMinIndentation = literal.getContent().getMinimalIndentation();
    if (contentMinIndentation == null) return indentation;
    if (contentMinIndentation < indentation) return 0;
    return indentation;
  }

  public static @Nullable Integer getMinimalIndentation(HCLHeredocContent content) {
    ASTNode[] children = content.getNode().getChildren(null);
    ASTNode prev = null;
    int indentation = Integer.MAX_VALUE;
    for (ASTNode child : children) {
      if (child.getElementType() == HCLElementTypes.HD_EOL) {
        if (prev != null && prev.getElementType() == HCLElementTypes.HD_EOL) {
          return 0;
        }
      }
      else {
        indentation = Math.min(indentation, HCLPsiImplUtilsKt.getIndentation(child.getChars()));
      }
      prev = child;
    }
    if (indentation == Integer.MAX_VALUE) return null;
    else return indentation;
  }

  public static String getValue(HCLHeredocContent content) {
    return getValue(content, 0);
  }

  public static String getValue(HCLHeredocContent content, int trimFirst) {
    StringBuilder builder = new StringBuilder();
    ASTNode[] children = content.getNode().getChildren(null);
    for (ASTNode it : children) {
      if (it.getElementType() == HCLElementTypes.HD_EOL) {
        builder.append(it.getChars()); // TODO: maybe just simple '\n' ?
      }
      else {
        builder.append(it.getChars().subSequence(trimFirst, it.getChars().length()));
      }
    }
    return builder.toString();
  }

  public static List<String> getLines(HCLHeredocContent content) {
    PsiElement parent = content.getParent();
    int indentation = 0;
    if (parent instanceof HCLHeredocLiteral literal) {
      Integer i = literal.getIndentation();
      indentation = i != null ? i : 0;
    }
    return getLinesInternal(content, indentation, false);
  }

  public static List<String> getLinesWithEOL(HCLHeredocContent content) {
    PsiElement parent = content.getParent();
    int indentation = 0;
    if (parent instanceof HCLHeredocLiteral literal) {
      Integer i = literal.getIndentation();
      indentation = i != null ? i : 0;
    }
    return getLinesInternal(content, indentation, true);
  }

  public static List<CharSequence> getLinesRaw(HCLHeredocContent content) {
    return new ArrayList<>(getLinesInternal(content, 0, false));
  }

  public static List<String> getLinesInternal(HCLHeredocContent content) {
    return getLinesInternal(content, 0, true);
  }

  public static List<String> getLinesInternal(HCLHeredocContent content, int indentation) {
    return getLinesInternal(content, indentation, true);
  }

  public static List<String> getLinesInternal(HCLHeredocContent content, int indentation, boolean eols) {
    ASTNode[] children = content.getNode().getChildren(null);
    List<String> result = new ArrayList<>((children.length + 1) / 2);
    ASTNode prev = null;
    for (ASTNode child : children) {
      if (child.getElementType() == HCLElementTypes.HD_EOL) {
        if (prev != null) {
          result.add(prev.getText().substring(indentation) + (eols ? child.getText() : ""));
          prev = null;
        }
        else {
          result.add(eols ? child.getText() : "");
        }
      }
      else {
        assert prev == null : "Unexpected heredoc content:\n" + DebugUtil.psiToString(content, true);
        prev = child;
      }
    }
    if (prev != null) {
      result.add(prev.getText().substring(indentation));
    }
    return result;
  }

  public static int getLinesCount(HCLHeredocContent content) {
    ASTNode node = content.getNode();
    ASTNode cn = node.getFirstChildNode();
    int counter = 0;
    while (cn != null) {
      if (cn.getElementType() == HCLElementTypes.HD_EOL) counter++;
      cn = cn.getTreeNext();
    }
    return counter;
  }

  public static boolean getValue(HCLBooleanLiteral literal) {
    return literal.textMatches("true");
  }

  public static Number getValue(HCLNumberLiteral literal) {
    String text = literal.getText();
    return getNumericValue(text);
  }

  /**
   * Returns either Double, Integer or Long
   */
  // TODO: Check support of hex values and other formats
  private static Number getNumericValue(String text) {
    String base;
    long suffix;
    int lastIndex = text.length() - 1;
    if ("KMGB".indexOf(Character.toUpperCase(text.charAt(lastIndex))) >= 0) {
      int index;
      if ("KMGB".indexOf(Character.toUpperCase(text.charAt(lastIndex - 1))) >= 0) {
        index = lastIndex - 1;
      }
      else {
        index = lastIndex;
      }
      base = text.substring(0, index);
      suffix = getSuffixValue(text.substring(index));
    }
    else {
      base = text;
      suffix = 1;
    }
    Integer intValue = toIntOrNull(base);
    if (intValue != null) {
      long l = intValue * suffix;
      if (l > Integer.MAX_VALUE) return l;
      return (int)l;
    }
    Double doubleValue = toDoubleOrNull(base);
    if (doubleValue != null) {
      return doubleValue * suffix;
    }
    throw new NumberFormatException("Non-number value '" + base + "'");
  }

  private static @Nullable Integer toIntOrNull(String s) {
    try {
      return Integer.parseInt(s);
    }
    catch (NumberFormatException e) {
      return null;
    }
  }

  private static @Nullable Double toDoubleOrNull(String s) {
    try {
      return Double.parseDouble(s);
    }
    catch (NumberFormatException e) {
      return null;
    }
  }

  private static long getSuffixValue(String suffix) {
    int base;
    switch (suffix.length()) {
      case 1 -> base = 1000;
      case 2 -> {
        LOG.assertTrue(Character.toLowerCase(suffix.charAt(1)) == 'b', "Second suffix char must be 'b' or 'B': " + suffix);
        base = 1024;
      }
      default -> throw new IllegalArgumentException("Unsupported suffix '" + suffix + "'");
    }
    return switch (Character.toLowerCase(suffix.charAt(0))) {
      case 'k' -> pow(base, 1);
      case 'm' -> pow(base, 2);
      case 'g' -> pow(base, 3);
      default -> throw new IllegalArgumentException("Unsupported suffix '" + suffix + "'");
    };
  }

  private static long pow(int a, int b) {
    if (b == 0) return 1;
    long result = a;
    for (int i = 1; i <= b - 1; i++) {
      result *= a;
    }
    return result;
  }

  public static String getId(HCLIdentifier identifier) {
    return Objects.requireNonNull(identifier.getFirstChild()).getText();
  }
}
