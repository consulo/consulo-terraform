// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.refactoring;

import consulo.language.editor.PsiEquivalenceUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiRecursiveVisitor;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.hil.psi.ILExpression;
import org.intellij.terraform.hil.psi.ILRecursiveVisitor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ILRefactoringUtil {
  private ILRefactoringUtil() {
  }

  public static @Nullable ILExpression getSelectedExpression(PsiElement element1, PsiElement element2) {
    PsiElement parent = PsiTreeUtil.findCommonParent(element1, element2);
    if (parent != null && !(parent instanceof ILExpression)) {
      parent = PsiTreeUtil.getParentOfType(parent, ILExpression.class);
    }
    if (parent == null) {
      return null;
    }
    if (!(parent instanceof ILExpression expression)) {
      return null;
    }
    if (element1 == PsiTreeUtil.getDeepestFirst(parent) && element2 == PsiTreeUtil.getDeepestLast(parent)) {
      return expression;
    }
    return null;
  }

  public static List<PsiElement> getOccurrences(PsiElement pattern, @Nullable PsiElement context) {
    if (context == null) {
      return Collections.emptyList();
    }
    List<PsiElement> occurrences = new ArrayList<>();
    context.acceptChildren(new MyRecursiveVisitor(pattern, occurrences));
    return occurrences;
  }

  private static class MyRecursiveVisitor extends ILRecursiveVisitor implements PsiRecursiveVisitor {
    private final PsiElement pattern;
    private final List<PsiElement> occurrences;

    MyRecursiveVisitor(PsiElement pattern, List<PsiElement> occurrences) {
      this.pattern = pattern;
      this.occurrences = occurrences;
    }

    @Override
    public void visitElement(PsiElement element) {
      if (PsiEquivalenceUtil.areElementsEquivalent(element, pattern)) {
        occurrences.add(element);
        return;
      }
      super.visitElement(element);
    }
  }


  private static String deleteNonLetterFromString(String string) {
    Pattern pattern = Pattern.compile("[^a-zA-Z_]+");
    Matcher matcher = pattern.matcher(string);
    return matcher.replaceAll("_");
  }

  private static String trimChar(String s, char c) {
    int start = 0;
    int end = s.length();
    while (start < end && s.charAt(start) == c) start++;
    while (end > start && s.charAt(end - 1) == c) end--;
    return s.substring(start, end);
  }

  public static Collection<String> generateNames(String name) {
    name = StringUtil.decapitalize(deleteNonLetterFromString(StringUtil.unquoteString(name.replace('.', '_'))));
    name = StringUtil.trimStart(StringUtil.trimStart(name, "get"), "is");
    name = trimChar(name, '_');
    int length = name.length();
    LinkedHashSet<String> possibleNames = new LinkedHashSet<>();
    for (int i = Math.max(0, length - 25); i <= length - 1; i++) {
      if (Character.isLetter(name.charAt(i)) &&
          (i == 0 || name.charAt(i - 1) == '_' || Character.isLowerCase(name.charAt(i - 1)) && Character.isUpperCase(name.charAt(i)))) {
        possibleNames.add(StringUtil.decapitalize(name.substring(i)));
      }
    }
    // prefer shorter names
    List<String> reversed = new ArrayList<>(possibleNames);
    Collections.reverse(reversed);
    List<String> result = new ArrayList<>(reversed.size());
    for (String it : reversed) {
      String name1 = it;
      if (name1.indexOf('_') == -1) {
        result.add(name1);
        continue;
      }
      name1 = StringUtil.capitalizeWords(name1, "_", true, true);
      result.add(StringUtil.decapitalize(name1.replaceAll("_", "")));
    }
    return result;
  }

  public static Collection<String> generateNamesByType(String name) {
    name = StringUtil.decapitalize(deleteNonLetterFromString(name.replace('.', '_')));
    name = toUnderscoreCase(name);
    return List.of(name.substring(0, 1), name);
  }

  private static String toUnderscoreCase(String name) {
    StringBuilder buffer = new StringBuilder();
    int length = name.length();

    for (int i = 0; i <= length - 1; i++) {
      char ch = name.charAt(i);
      if (ch != '-') {
        buffer.append(Character.toLowerCase(ch));
      }
      else {
        buffer.append("_");
      }

      if (Character.isLetterOrDigit(ch)) {
        if (Character.isUpperCase(ch)) {
          if (i + 2 < length) {
            char chNext = name.charAt(i + 1);
            char chNextNext = name.charAt(i + 2);

            if (Character.isUpperCase(chNext) && Character.isLowerCase(chNextNext)) {

              buffer.append('_');
            }
          }
        }
        else if (Character.isLowerCase(ch) || Character.isDigit(ch)) {
          if (i + 1 < length) {
            char chNext = name.charAt(i + 1);
            if (Character.isUpperCase(chNext)) {
              buffer.append('_');
            }
          }
        }
      }
    }
    return buffer.toString();
  }

}
