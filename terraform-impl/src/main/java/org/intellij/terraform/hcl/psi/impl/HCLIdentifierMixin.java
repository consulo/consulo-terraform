// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.content.scope.SearchScope;
import consulo.language.ast.ASTNode;
import consulo.language.impl.ast.LeafElement;
import consulo.language.psi.PsiElement;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.hcl.psi.HCLElementGenerator;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.jspecify.annotations.Nullable;

import java.util.regex.Pattern;
import java.util.Objects;

@NullMarked
public abstract class HCLIdentifierMixin extends HCLValueWithReferencesMixin implements HCLIdentifier {
  public static final Pattern IDENTIFIER_PATTERN = Pattern.compile("[a-zA-Z\\.\\-_][0-9a-zA-Z\\.\\-_]*");

  public HCLIdentifierMixin(ASTNode node) {
    super(node);
  }

  @Override
  public PsiElement setName(String s) {
    if (IDENTIFIER_PATTERN.matcher(s).matches()) {
      // Safe to replace ast node
      ((LeafElement)Objects.requireNonNull(getNode().getFirstChildNode())).replaceWithText(s);
      return this;
    }
    else {
      // Replace identifier with string literal
      return new HCLElementGenerator(getProject()).createStringLiteral(s);
    }
  }

  @Override
  public @Nullable String getName() {
    return getId();
  }

  @Override
  public SearchScope getUseScope() {
    return ExtensionsKt.getTerraformSearchScope(this);
  }
}
