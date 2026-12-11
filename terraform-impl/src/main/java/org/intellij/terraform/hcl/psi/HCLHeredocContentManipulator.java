// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi;

import consulo.annotation.component.ExtensionImpl;
import consulo.document.util.TextRange;
import consulo.language.ast.ASTNode;
import consulo.language.ast.TokenSet;
import consulo.language.impl.ast.LeafElement;
import consulo.language.impl.ast.TreeElement;
import consulo.language.psi.AbstractElementManipulator;
import consulo.language.util.IncorrectOperationException;
import consulo.util.lang.Pair;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.psi.impl.HCLHeredocContentMixin;
import org.intellij.terraform.hcl.psi.impl.HCLPsiImplUtils;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@ExtensionImpl
public class HCLHeredocContentManipulator extends AbstractElementManipulator<HCLHeredocContent> {

  // There two major cases:
  // 1. all content replaced with actual diff very small (full heredoc injection):
  // 1.1 One line modified
  // 1.2 One line added
  // 1.3 One line removed
  // 2. one line content (probably not all) replaced with any diff (HIL injection)
  // This cases should work quite fast

  @Override
  @SuppressWarnings("NullAway")
  public HCLHeredocContent handleContentChange(HCLHeredocContent element, TextRange range, String newContent)
    throws IncorrectOperationException {
    if (range.getLength() == 0 && element.getLinesCount() == 0) {
      // Replace empty with something
      return replaceStupidly(element, newContent);
    }

    //////////
    // Calculate affected elements (strings) (based on offsets)

    int offset = 0;
    List<String> lines = HCLPsiImplUtils.getLinesWithEOL(element);
    List<TextRange> ranges = new ArrayList<>(lines.size());
    for (String it : lines) {
      TextRange r = TextRange.from(offset, it.length());
      offset += it.length();
      ranges.add(r);
    }

    List<Integer> linesToChange = new ArrayList<>();
    for (int i = 0; i < ranges.size(); i++) {
      if (ranges.get(i).intersects(range)) linesToChange.add(i);
    }
    assert !linesToChange.isEmpty();
    int startString = linesToChange.get(0);
    int endString = linesToChange.get(linesToChange.size() - 1);

    TreeElement node = (TreeElement)element.getNode();

    String prefixStartString = lines.get(startString).substring(0, range.getStartOffset() - ranges.get(startString).getStartOffset());
    String suffixEndString = lines.get(endString).substring(range.getEndOffset() - ranges.get(endString).getStartOffset());

    //////////
    // Prepare new lines content

    String newText = prefixStartString + newContent + suffixEndString;
    List<Pair<String, Boolean>> newLines = getReplacementLines(newText);

    //////////
    // Replace nodes

    if (!newLines.isEmpty() && !newLines.get(newLines.size() - 1).getSecond() &&
        !(element.getTextLength() == range.getEndOffset() && !newText.endsWith("\n"))) {
      throw new IllegalStateException("Last line should have line separator. New text: '" + newText + "'\nNew lines:" + newLines);
    }

    ASTNode endLine = lookupLine(node, endString);
    ASTNode stopNode = endLine != null ? nextLine(endLine) : null;
    ASTNode iter = lookupLine(node, startString);
    for (Pair<String, Boolean> pair : newLines) {
      String line = pair.getFirst();
      if (iter != null && iter != stopNode) {
        // Replace existing lines
        ASTNode next = nextLine(iter);
        if (HCLHeredocContentManipulatorKt.isHD_EOL(iter)) {
          // Line was empty.
          if (line.isEmpty()) {
            // Left intact
          }
          else {
            // Add HD_LINE before 'iter' (HD_EOL)
            node.addLeaf(HCLElementTypes.HD_LINE, line, iter);
          }
        }
        else {
          assert iter.getElementType() == HCLElementTypes.HD_LINE;
          if (line.isEmpty()) {
            // Remove HD_LINE; HD_EOL would be preserved
            node.removeChild(iter);
          }
          else {
            if (!iter.getText().equals(line)) {
              // Replace node text
              ((LeafElement)iter).replaceWithText(line);
            }
          }
        }
        iter = next;
      }
      else {
        // Add new lines to end
        if (iter == null) {
          ASTNode lcn = element.getNode().getLastChildNode();
          if (lcn != null) {
            if (HCLHeredocContentManipulatorKt.isHD_EOL(lcn)) {
              node.addLeaf(HCLElementTypes.HD_EOL, "\n", lcn);
              node.addLeaf(HCLElementTypes.HD_LINE, line, lcn);
            }
            else assert false;
          }
          else {
            node.addLeaf(HCLElementTypes.HD_LINE, line, null);
            node.addLeaf(HCLElementTypes.HD_EOL, "\n", null);
          }
        }
        else if (stopNode != null) {
          ASTNode sNP = stopNode.getTreePrev();
          if (sNP == null) {
            node.addLeaf(HCLElementTypes.HD_LINE, line, stopNode);
            node.addLeaf(HCLElementTypes.HD_EOL, "\n", stopNode);
          }
          else {
            assert HCLHeredocContentManipulatorKt.isHD_EOL(sNP);
            node.addLeaf(HCLElementTypes.HD_EOL, "\n", sNP);
            node.addLeaf(HCLElementTypes.HD_LINE, line, sNP);
          }
        }
        else assert false;
      }
    }
    // Remove extra lines
    if (iter != null && iter != stopNode) {
      ASTNode iTP = iter.getTreePrev();
      if (iTP != null && HCLHeredocContentManipulatorKt.isHD_EOL(iTP)) {
        if (stopNode == null) {
          node.removeRange(iTP, node.getLastChildNode());
        }
        else {
          node.removeRange(iTP, stopNode.getTreePrev());
        }
      }
      else {
        node.removeRange(iter, stopNode);
      }
    }
    ASTNode last = node.getLastChildNode();
    assert last == null || HCLHeredocContentManipulatorKt.isHD_EOL(last);

    check(element);
    return element;
  }

  private static void check(HCLHeredocContent element) {
    ASTNode node = element.getNode();
    ASTNode[] lines = node.getChildren(TokenSet.create(HCLElementTypes.HD_LINE));
    for (ASTNode line : lines) {
      assert HCLHeredocContentManipulatorKt.isHD_EOL(Objects.requireNonNull(line.getTreeNext())) : "Line HD_LINE (" + line.getText() + ") should be terminated with HD_EOL";
    }
  }

  public static List<Pair<String, Boolean>> getReplacementLines(String newText) {
    if (newText.isEmpty()) return List.of();
    // TODO: Convert line separators to \n ?
    List<Pair<String, Boolean>> result = new ArrayList<>();
    for (String it : splitByLinesKeepSeparators(newText)) {
      String line = it.endsWith("\n") ? it.substring(0, it.length() - 1) : it;
      result.add(Pair.create(line, it.endsWith("\n")));
    }
    return result;
  }

  private static List<String> splitByLinesKeepSeparators(String text) {
    List<String> result = new ArrayList<>();
    int start = 0;
    int i = 0;
    int length = text.length();
    while (i < length) {
      char c = text.charAt(i);
      if (c == '\n') {
        result.add(text.substring(start, i + 1));
        start = i + 1;
      }
      else if (c == '\r') {
        int end = i + 1 < length && text.charAt(i + 1) == '\n' ? i + 2 : i + 1;
        result.add(text.substring(start, end));
        start = end;
        i = end - 1;
      }
      i++;
    }
    if (start < length) {
      result.add(text.substring(start));
    }
    return result;
  }

  private static @Nullable ASTNode lookupLine(TreeElement node, int n) {
    ASTNode cn = node.getFirstChildNode();
    int counter = 0;
    while (cn != null) {
      if (counter == n) return cn;
      if (cn.getElementType() == HCLElementTypes.HD_EOL) counter++;
      cn = cn.getTreeNext();
    }
    return null;
  }

  private static @Nullable ASTNode nextLine(ASTNode node) {
    if (HCLHeredocContentManipulatorKt.isHD_EOL(node)) {
      return node.getTreeNext();
    }
    else {
      ASTNode next = node.getTreeNext();
      return next != null ? next.getTreeNext() : null;
    }
  }

  @Override
  public HCLHeredocContent handleContentChange(HCLHeredocContent element, String newContent) {
    if (element instanceof HCLHeredocContentMixin) {
      return handleContentChange(element, TextRange.from(0, element.getTextLength()), newContent);
    }
    return replaceStupidly(element, newContent);
  }

  @SuppressWarnings("NullAway")
  private static HCLHeredocContent replaceStupidly(HCLHeredocContent element, String newContent) {
    // Do simple full replacement
    List<Pair<String, Boolean>> newLines = getReplacementLines(newContent);

    ASTNode node = element.getNode();
    if (node.getFirstChildNode() != null) {
      node.removeRange(node.getFirstChildNode(), null);
    }
    for (Pair<String, Boolean> pair : newLines) {
      String line = pair.getFirst();
      if (!line.isEmpty()) node.addLeaf(HCLElementTypes.HD_LINE, line, null);
      node.addLeaf(HCLElementTypes.HD_EOL, "\n", null);
    }
    return element;
  }

  @Override
  public TextRange getRangeInElement(HCLHeredocContent element) {
    if (element.getTextLength() == 0) return TextRange.EMPTY_RANGE;
    return TextRange.from(0, element.getTextLength() - 1);
  }

  @Override
  public Class<HCLHeredocContent> getElementClass() {
    return HCLHeredocContent.class;
  }
}
