// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.documentation;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.editor.documentation.DocumentationMarkup;
import consulo.language.editor.documentation.DocumentationProviderEx;
import consulo.language.psi.PsiElement;
import consulo.language.psi.SmartPointerManager;
import consulo.util.lang.xml.XmlStringUtil;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Local documentation for Terraform elements.
 * <p>
 * Remote documentation (markdown files downloaded from the provider registry and rendered to HTML) is not supported:
 * the documentation text is always built from the bundled/local metadata, and the registry web page is exposed as the external
 * documentation url.
 */
public abstract class TfBaseDocumentationProvider extends DocumentationProviderEx {

  @RequiredReadAction
  protected boolean computeDocumentationTarget(PsiElement element) {
    if (!(element instanceof HCLElement)) return false;
    if (element instanceof HCLIdentifier && TfPsiPatterns.RootBlock.accepts(element.getParent())) return false; //TODO IJPL-158379
    return true;
  }

  @RequiredReadAction
  protected static String computePresentation(PsiElement element) {
    return HCLDocumentationUtilsKt.getHelpWindowHeader(element);
  }

  @RequiredReadAction
  protected static String computeDocumentationHint(PsiElement element) {
    String description = LocalTfDocumentationProvider.fetchLocalDescription(element);
    return description != null ? description : HCLDocumentationUtilsKt.NO_DOC;
  }

  @RequiredReadAction
  protected static String computeDocumentation(PsiElement element) {
    String docText = LocalTfDocumentationProvider.fetchLocalDescription(element);
    return DocumentationMarkup.DEFINITION_START + XmlStringUtil.escapeString(computePresentation(element)) + DocumentationMarkup.DEFINITION_END +
           DocumentationMarkup.CONTENT_START + (docText != null ? docText : HCLDocumentationUtilsKt.NO_DOC) + DocumentationMarkup.CONTENT_END;
  }

  @RequiredReadAction
  protected static @Nullable List<String> computeExternalUrls(PsiElement element) {
    if (LocalTfDocumentationProvider.fetchLocalDescription(element) == null) return null;
    List<@Nullable String> urls = TfWebDocUrlProvider.INSTANCE.getDocumentationUrl(SmartPointerManager.createPointer(element));
    String externalUrl = urls.isEmpty() ? null : urls.get(0);
    return externalUrl != null ? List.of(externalUrl) : null;
  }
}
