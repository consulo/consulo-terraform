// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.codeinsight;

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionProvider;
import consulo.language.editor.completion.CompletionType;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.pattern.PsiFilePattern;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiErrorElement;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.patterns.HCLPatterns;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.jspecify.annotations.Nullable;

import static consulo.language.pattern.PlatformPatterns.psiElement;

public abstract class HclObjectKeyCompletionProvider implements CompletionProvider {
  public void registerTo(CompletionContributor contributor, PsiFilePattern.Capture<HCLFile> filePattern) {
    contributor.extend(CompletionType.BASIC, objectKeyInEmptyObjectPattern(filePattern), this);
    contributor.extend(CompletionType.BASIC, objectKeyWhileTypingPattern(filePattern), this);
    contributor.extend(CompletionType.BASIC, objectKeyAfterPropertyPattern(filePattern), this);
  }

  protected @Nullable HCLObject getParentHclObject(CompletionParameters parameters) {
    PsiElement parent = parameters.getPosition().getParent();
    if (parent instanceof HCLObject object) return object;
    PsiElement grandParent = parent != null ? parent.getParent() : null;
    return grandParent instanceof HCLObject object ? object : null;
  }

  // property = { <caret> }
  // property = { "<caret>" }
  // property { <caret> }
  // property { "<caret>" }
  private static PsiElementPattern.Capture<PsiElement> objectKeyInEmptyObjectPattern(PsiFilePattern.Capture<HCLFile> filePattern) {
    return psiElement().withElementType(HCLTokenTypes.IDENTIFYING_LITERALS)
      .inFile(filePattern)
      .withParent(HCLPatterns.Object)
      .withSuperParent(2, HCLPatterns.PropertyOrBlock)
      .withSuperParent(3, HCLPatterns.Object);
  }

  // property = { <caret>a = "" }
  // property = { "<caret>a" = "" }
  // property { <caret> = "" }
  // property { "<caret>" = "" }
  private static PsiElementPattern.Capture<PsiElement> objectKeyWhileTypingPattern(PsiFilePattern.Capture<HCLFile> filePattern) {
    return psiElement().withElementType(HCLTokenTypes.IDENTIFYING_LITERALS)
      .inFile(filePattern)
      .withParent(HCLPatterns.IdentifierOrStringLiteral)
      .withSuperParent(2, HCLPatterns.Property)
      .withSuperParent(3, HCLPatterns.Object)
      .withSuperParent(4, HCLPatterns.PropertyOrBlock)
      .withSuperParent(5, HCLPatterns.Object)
      .withSuperParent(6, HCLPatterns.Block);
  }

  // property = { a="" <caret> }
  private static PsiElementPattern.Capture<PsiElement> objectKeyAfterPropertyPattern(PsiFilePattern.Capture<HCLFile> filePattern) {
    return psiElement().withElementType(HCLTokenTypes.IDENTIFYING_LITERALS)
      .inFile(filePattern)
      .withParent(psiElement(PsiErrorElement.class))
      .withSuperParent(2, HCLPatterns.Object)
      .withSuperParent(3, HCLPatterns.PropertyOrBlock)
      .withSuperParent(4, HCLPatterns.Object)
      .withSuperParent(5, HCLPatterns.Block);
  }
}
