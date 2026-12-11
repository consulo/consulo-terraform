// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi;

import consulo.application.progress.ProgressManager;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiWhiteSpace;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.IndexSelectExpression;
import org.intellij.terraform.hcl.psi.common.SelectExpression;
import org.jspecify.annotations.Nullable;
import java.util.Objects;

/**
 * Various helper methods for working with PSI of JSON language.
 */
public final class HCLPsiUtil {
  private HCLPsiUtil() {
  }

  public static @Nullable PsiElement getIdentifierPsi(HCLElement element) {
    if (element instanceof HCLProperty) return element.getFirstChild();
    if (element instanceof HCLBlock) {
      PsiElement[] children = element.getChildren();
      for (int i = children.length - 1; i >= 0; i--) {
        if (!(children[i] instanceof HCLObject)) return children[i];
      }
      return null;
    }
    return null;
  }

  /**
   * Checks that PSI element represents exact key of HCL property
   *
   * @param element PSI element to check
   * @return whether this PSI element is property key
   */
  public static boolean isPropertyKey(PsiElement element) {
    PsiElement parent = element.getParent();
    return parent instanceof HCLProperty property && element == property.getNameElement();
  }

  /**
   * Checks that PSI element is part of a key of HCL property
   * E.g. `a.b = true`
   *
   * @param element PSI element to check
   * @return whether this PSI element is property key
   */
  public static boolean isPartOfPropertyKey(PsiElement element) {
    HCLProperty property = PsiTreeUtil.getParentOfType(element, HCLProperty.class, true);
    if (property != null) {
      if (PsiTreeUtil.isAncestor(property.getNameElement(), element, false)) return true;
    }
    return false;
  }

  public static boolean isBlockNameElement(HCLStringLiteral element, int ordinal) {
    if (!(element.getParent() instanceof HCLBlock parent)) return false;
    HCLElement[] nameElements = parent.getNameElements();
    return ordinal >= 0 && ordinal < nameElements.length && nameElements[ordinal] == element;
  }

  /**
   * Checks that PSI element represents value of HCL property
   * E.g. `a = b`
   *
   * @param element PSI element to check
   * @return whether this PSI element is property value
   */
  public static boolean isPropertyValue(PsiElement element) {
    PsiElement parent = element.getParent();
    return parent instanceof HCLProperty property && element == property.getValue();
  }

  /**
   * Checks that PSI element represents part of a value of HCL property
   * E.g. `a = b.c`
   *
   * @param element PSI element to check
   * @return whether this PSI element is property value
   */
  public static boolean isPartOfPropertyValue(PsiElement element) {
    HCLProperty property = PsiTreeUtil.getParentOfType(element, HCLProperty.class, true);
    if (property != null) {
      if (PsiTreeUtil.isAncestor(property.getValue(), element, false)) return true;
    }
    return false;
  }

  /**
   * Returns text of the given PSI element. Unlike obvious {@link PsiElement#getText()} this method unescapes text of the element if latter
   * belongs to injected code fragment using {@link InjectedLanguageManager#getUnescapedText}.
   *
   * @param element PSI element which text is needed
   * @return text of the element with any host escaping removed
   */
  public static String getElementTextWithoutHostEscaping(PsiElement element) {
    InjectedLanguageManager manager = InjectedLanguageManager.getInstance(element.getProject());
    if (manager.isInjectedFragment(Objects.requireNonNull(element.getContainingFile()))) {
      return manager.getUnescapedText(element);
    }
    else {
      return element.getText();
    }
  }

  /**
   * Returns content of the string literal (without escaping) striving to preserve as much of user data as possible.
   * <ul>
   * <li>If literal length is greater than one and it starts and ends with the same quote and the last quote is not escaped, returns
   * text without first and last characters.</li>
   * <li>Otherwise if literal still begins with a quote, returns text without first character only.</li>
   * <li>Returns unmodified text in all other cases.</li>
   * </ul>
   *
   * @param text presumably result of {@link HCLStringLiteral#getText()}
   */
  public static String stripQuotes(String text) {
    if (!text.isEmpty()) {
      char firstChar = text.charAt(0);
      char lastChar = text.charAt(text.length() - 1);
      if (firstChar == '\'' || firstChar == '"') {
        if (text.length() > 1 && firstChar == lastChar && !isEscapedChar(text, text.length() - 1)) {
          return text.substring(1, text.length() - 1);
        }
        return text.substring(1);
      }
    }
    return text;
  }

  /**
   * Checks that character in given position is escaped with backslashes.
   *
   * @param text     text character belongs to
   * @param position position of the character
   * @return whether character at given position is escaped, i.e. preceded by odd number of backslashes
   */
  public static boolean isEscapedChar(String text, int position) {
    int count = 0;
    int i = position - 1;
    while (i >= 0 && text.charAt(i) == '\\') {
      count++;
      i--;
    }
    return count % 2 != 0;
  }

  public static PsiReference[] getReferencesSelectAware(@Nullable PsiElement e) {
    ProgressManager.checkCanceled();
    if (e == null) return PsiReference.EMPTY_ARRAY;
    if (e instanceof SelectExpression<?> select) {
      if (e instanceof IndexSelectExpression<?>) {
        return getReferencesSelectAware(select.getFrom());
      }
      PsiElement field = select.getField();
      if (field == null) return PsiReference.EMPTY_ARRAY;
      if (field instanceof HCLNumberLiteral) {
        return getReferencesSelectAware(select.getFrom());
      }
      return field.getReferences();
    }
    if (e instanceof HCLForObjectExpression forObject) {
      return forObject.getValue().getReferences();
    }
    return e.getReferences();
  }

  public static boolean isUnderPropertyUnderPropertyWithObjectValue(@Nullable PsiElement element) {
    HCLProperty property = PsiTreeUtil.getParentOfType(element, HCLProperty.class, true);
    if (property == null) return false;
    PsiElement parent = property.getParent();
    return parent instanceof HCLObject && parent.getParent() instanceof HCLProperty;
  }

  public static boolean isUnderPropertyInsideObjectConditionalExpression(@Nullable PsiElement element) {
    HCLProperty property = PsiTreeUtil.getParentOfType(element, HCLProperty.class, true);
    if (property == null) return false;
    PsiElement parent = property.getParent();
    return parent instanceof HCLObject && parent.getParent() instanceof HCLConditionalExpression;
  }

  public static boolean isUnderPropertyUnderPropertyWithObjectValueAndArray(@Nullable PsiElement element) {
    HCLProperty property = PsiTreeUtil.getParentOfType(element, HCLProperty.class, true);
    if (property == null) return false;
    PsiElement parent = property.getParent();
    if (!(parent instanceof HCLObject)) return false;
    PsiElement pp = parent.getParent();
    return pp instanceof HCLArray && pp.getParent() instanceof HCLProperty;
  }

  public static boolean isUnderPropertyInsideObjectArgument(@Nullable PsiElement element) {
    HCLProperty property = PsiTreeUtil.getParentOfType(element, HCLProperty.class, true);
    if (property == null) return false;
    PsiElement parent = property.getParent();
    return parent instanceof HCLObject && parent.getParent() instanceof HCLParameterList;
  }

  public static @Nullable HCLProperty getRequiredProviderProperty(PsiElement receiver) {
    HCLProperty providerProperty;
    if (receiver instanceof HCLProperty property) {
      providerProperty = property;
    }
    else if (receiver instanceof Identifier && receiver.getParent() instanceof HCLProperty parentProperty) {
      providerProperty = parentProperty;
    }
    else {
      return null;
    }

    if (!(providerProperty.getParent() instanceof HCLObject requiredProvidersObject)) return null;
    if (!(requiredProvidersObject.getParent() instanceof HCLBlock providerBlock)) return null;
    if (!TfPsiPatterns.TfRequiredProvidersBlock.accepts(providerBlock)) {
      return null;
    }
    return providerProperty;
  }

  public static @Nullable PsiElement getPrevSiblingNonWhiteSpace(PsiElement receiver) {
    PsiElement e = receiver.getPrevSibling();
    while (e != null) {
      if (!(e instanceof PsiWhiteSpace)) return e;
      e = e.getPrevSibling();
    }
    return null;
  }

  public static @Nullable PsiElement getNextSiblingNonWhiteSpace(PsiElement receiver) {
    PsiElement e = receiver.getNextSibling();
    while (e != null) {
      if (!(e instanceof PsiWhiteSpace)) return e;
      e = e.getNextSibling();
    }
    return null;
  }
}
