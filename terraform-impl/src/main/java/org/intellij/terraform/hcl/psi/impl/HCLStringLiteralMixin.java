// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.content.scope.SearchScope;
import consulo.language.ast.ASTNode;
import consulo.language.impl.ast.LeafElement;
import consulo.language.psi.LiteralTextEscaper;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.util.IncorrectOperationException;
import consulo.logging.Logger;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.psi.HCLElementGenerator;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.jspecify.annotations.Nullable;
import java.util.Objects;

@NullMarked
public abstract class HCLStringLiteralMixin extends HCLLiteralImpl implements HCLStringLiteral {
  public static final Logger LOG = Logger.getInstance(HCLStringLiteralMixin.class);

  public HCLStringLiteralMixin(ASTNode node) {
    super(node);
  }

  @Override
  public boolean isValidHost() {
    return true;
  }

  @Override
  public HCLStringLiteralMixin updateText(String s) {
    return updateText(s, true);
  }

  private HCLStringLiteralMixin updateText(String s, boolean changeQuotes) {
    if (s.length() < 2) {
      String message = "New text '" + s + "' too short: " + s.length();
      LOG.error(message);
      throw new IncorrectOperationException(message);
    }
    assert s.length() >= 2;
    char quote = s.charAt(0);
    if (quote != s.charAt(s.length() - 1)) {
      String message = "First '" + quote + "' and last '" + s.charAt(s.length() - 1) + "' quotes mismatch, text: " + s;
      LOG.error(message);
      throw new IncorrectOperationException(message);
    }
    if (!(quote == '\'' || quote == '"')) {
      String message = "Quote symbol not ''' or '\"' : " + quote;
      LOG.error(message);
      throw new IncorrectOperationException(message);
    }
    StringBuilder buffer = new StringBuilder(s);

    // TODO: Use HIL-aware string escaper (?)

    // Fix quotes if needed
    char quoteSymbol = getQuoteSymbol();
    if (quote != quoteSymbol) {
      if (changeQuotes) {
        buffer.setCharAt(0, quoteSymbol);
        buffer.setCharAt(buffer.length() - 1, quoteSymbol);
      }
      else {
        return (HCLStringLiteralMixin)replace(new HCLElementGenerator(getProject()).createStringLiteral(buffer.toString(), null));
      }
    }
    ((LeafElement)Objects.requireNonNull(getNode().getFirstChildNode())).replaceWithText(buffer.toString());
    return this;
  }

  @Override
  public LiteralTextEscaper<HCLStringLiteralMixin> createLiteralTextEscaper() {
    return new HCLStringLiteralTextEscaper(this);
  }

  @Override
  public @Nullable String getName() {
    return this.getValue();
  }

  public HCLStringLiteralMixin setName(String s) {
    StringBuilder buffer = new StringBuilder(s.length());
    // TODO: Use HIL-aware string escaper (?)
    if (getNode().getElementType() == HCLElementTypes.SINGLE_QUOTED_STRING) {
      buffer.append('\'');
      StringUtil.escapeStringCharacters(s.length(), s, "\'", buffer);
      buffer.append('\'');
    }
    else {
      buffer.append('\"');
      StringUtil.escapeStringCharacters(s.length(), s, "\"", buffer);
      buffer.append('\"');
    }
    return updateText(buffer.toString());
  }

  @Override
  public SearchScope getUseScope() {
    return ExtensionsKt.getTerraformSearchScope(this);
  }

  @Override
  public GlobalSearchScope getResolveScope() {
    return ExtensionsKt.getTerraformSearchScope(this);
  }
}
