/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.intellij.terraform.hcl.spellchecker;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.document.util.TextRange;
import consulo.language.Language;
import consulo.language.ast.IElementType;
import consulo.language.psi.PsiComment;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiUtilCore;
import consulo.language.spellcheker.text.TextContent;
import consulo.language.spellcheker.text.TextContent.TextDomain;
import consulo.language.spellcheker.text.TextContentBuilder;
import consulo.language.spellcheker.text.TextExtractor;
import consulo.language.spellcheker.text.util.EscapeUtils;
import consulo.language.spellcheker.text.util.PsiUtils;
import consulo.util.lang.Pair;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLHeredocContent;
import org.intellij.terraform.hcl.psi.HCLHeredocLiteral;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Extracts natural language text from HCL files (and its dialects, e.g. Terraform):
 * comments, and {@code description} values (quoted strings or heredocs) with template parts marked as unknown.
 *
 * @author VISTALL
 * @since 2026-11-02
 */
@ExtensionImpl
public class HCLTextExtractor extends TextExtractor {
    private static final TextContentBuilder COMMENT_BUILDER =
        TextContentBuilder.FromPsi.removingIndents(" \t/*#").removingLineSuffixes(" \t*/");

    private static final TextContentBuilder HEREDOC_BUILDER = TextContentBuilder.FromPsi.removingIndents(" \t");

    @Override
    @RequiredReadAction
    protected @Nullable TextContent buildTextContent(PsiElement element, Set<TextDomain> allowedDomains) {
        if (element instanceof PsiComment) {
            if (!allowedDomains.contains(TextDomain.COMMENTS) || isShebang(element)) {
                return null;
            }
            return buildCommentContent(element);
        }

        if (element instanceof HCLStringLiteral literal) {
            if (!allowedDomains.contains(TextDomain.DOCUMENTATION) || !isDescriptionValue(literal)) {
                return null;
            }
            TextContent content = TextContentBuilder.FromPsi.build(literal, TextDomain.DOCUMENTATION);
            if (content == null) {
                return null;
            }
            TextContent withoutTemplates = markTemplatesUnknown(content, literal, literal.getTextFragments());
            return EscapeUtils.replaceBackslashEscapes(withoutTemplates).trimWhitespace();
        }

        if (element instanceof HCLHeredocContent heredoc) {
            if (!allowedDomains.contains(TextDomain.DOCUMENTATION)) {
                return null;
            }
            PsiElement heredocLiteral = heredoc.getParent();
            if (!(heredocLiteral instanceof HCLHeredocLiteral) || !isDescriptionValue(heredocLiteral)) {
                return null;
            }
            TextContent content = HEREDOC_BUILDER.build(heredoc, TextDomain.DOCUMENTATION);
            if (content == null) {
                return null;
            }
            return markTemplatesUnknown(content, heredoc, heredoc.getTextFragments()).trimWhitespace();
        }
        return null;
    }

    @RequiredReadAction
    private static @Nullable TextContent buildCommentContent(PsiElement comment) {
        IElementType type = PsiUtilCore.getElementType(comment);
        List<PsiElement> roots = PsiUtils.getNotSoDistantSimilarSiblings(
            comment,
            it -> it instanceof PsiComment && PsiUtilCore.getElementType(it) == type && !isShebang(it)
        );
        List<TextContent> fragments = new ArrayList<>();
        for (PsiElement root : roots) {
            TextContent fragment = COMMENT_BUILDER.build(root, TextDomain.COMMENTS);
            if (fragment != null) {
                fragments.add(fragment);
            }
        }
        return TextContent.joinWithWhitespace('\n', fragments);
    }

    @RequiredReadAction
    private static boolean isShebang(PsiElement comment) {
        return comment.getTextOffset() == 0 && comment.getText().startsWith("#!");
    }

    @RequiredReadAction
    private static boolean isDescriptionValue(PsiElement value) {
        PsiElement parent = value.getParent();
        return parent instanceof HCLProperty property
            && TfPsiPatterns.DescriptionProperty.accepts(property)
            && property.getValue() == value;
    }

    @RequiredReadAction
    private static TextContent markTemplatesUnknown(TextContent content, PsiElement host, List<Pair<TextRange, String>> fragments) {
        String hostText = host.getText();
        int hostStart = host.getTextRange().getStartOffset();
        List<TextContent.Exclusion> exclusions = new ArrayList<>();
        for (Pair<TextRange, String> fragment : fragments) {
            TextRange range = fragment.getFirst();
            if (range.getEndOffset() > hostText.length()) {
                continue;
            }
            String raw = range.substring(hostText);
            if (!raw.startsWith("${") && !raw.startsWith("%{")) {
                continue;
            }
            TextRange rangeInText = content.fileRangeToText(range.shiftRight(hostStart));
            if (rangeInText != null && !rangeInText.isEmpty()) {
                exclusions.add(TextContent.Exclusion.markUnknown(rangeInText));
            }
        }
        return exclusions.isEmpty() ? content : content.excludeRanges(exclusions);
    }

    @Override
    public Language getLanguage() {
        return HCLLanguage.INSTANCE;
    }
}
