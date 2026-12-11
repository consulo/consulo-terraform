// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.navigation;

import consulo.language.psi.PsiElement;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Static helpers (companion members) of the qualified name provider.
 * The {@code QualifiedNameProvider} extension itself is {@link HCLQualifiedNameProviderImpl}.
 */
public final class HCLQualifiedNameProvider {
  private HCLQualifiedNameProvider() {
  }

  public static @Nullable String getQualifiedName(@Nullable PsiElement element) {
    if (!(element instanceof HCLElement)) return null;

    if (element instanceof HCLBlock block) {
      return getFQN(block);
    }
    if (element instanceof HCLProperty) {
//      TODO: Implement
//      return getFQN(element)
    }
    return null;
  }

  public static @Nullable String getQualifiedModelName(@Nullable PsiElement element) {
    if (!(element instanceof HCLElement)) return null;

    if (element instanceof HCLBlock block) {
      return getModelFQN(block);
    }
    if (element instanceof HCLProperty property) {
      PsiElement parent = property.getParent();
      if (parent instanceof HCLBlock) { // Probably it's fake property, usual one would be under HCLObject
        String pName = getQualifiedModelName(parent);
        if (pName != null) {
          return pName + "." + property.getName();
        }
      }
      else if (parent instanceof HCLObject && parent.getParent() instanceof HCLBlock) {
        String pName = getQualifiedModelName(parent.getParent());
        if (pName != null) {
          return pName + "." + property.getName();
        }
      }
      else return property.getName();
      // TODO: Check cases when there no fqn of parent block
    }
    return null;
  }

  public static @Nullable String getFQN(HCLBlock block) {
    List<HCLElement> elements = Arrays.asList(block.getNameElements());

    if (TfPsiPatterns.ResourceRootBlock.accepts(block)) {
      elements = elements.subList(Math.min(1, elements.size()), elements.size());
    }
    else if (!(block.getParent() instanceof HCLFile)) {
      // TODO: Implement
    }
    String result = elements.stream()
      .map(it -> StringUtil.unescapeStringCharacters(HCLPsiUtil.stripQuotes(it.getText())))
      .collect(Collectors.joining("."));
    if (result.isEmpty()) return null;
    return result;
  }

  private static @Nullable String getModelFQN(HCLBlock block) {
    List<HCLElement> elements = Arrays.asList(block.getNameElements());
    PsiElement parent = block.getParent();
    String prefix = null;

    if (TfPsiPatterns.ResourceRootBlock.accepts(block)
        || TfPsiPatterns.DataSourceRootBlock.accepts(block)) {
      elements = elements.subList(0, Math.max(0, elements.size() - 1));
    }
    else if (!(parent instanceof HCLFile)) {
      if (parent instanceof HCLObject && parent.getParent() instanceof HCLBlock) {
        prefix = getQualifiedModelName(parent.getParent());
      }
      else {
        // TODO: Implement
      }
    }
    StringBuilder sb = new StringBuilder();
    if (prefix != null) {
      sb.append(prefix).append('.');
    }
    sb.append(elements.stream()
                .map(it -> StringUtil.unescapeStringCharacters(HCLPsiUtil.stripQuotes(it.getText())))
                .collect(Collectors.joining(".")));
    String result = sb.toString();
    if (result.isEmpty()) return null;
    return result;
  }
}
