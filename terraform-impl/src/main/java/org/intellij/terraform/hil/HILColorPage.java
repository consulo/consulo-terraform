// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

import consulo.annotation.component.ExtensionImpl;
import consulo.colorScheme.TextAttributesKey;
import consulo.colorScheme.setting.AttributesDescriptor;
import consulo.colorScheme.setting.ColorDescriptor;
import consulo.language.editor.colorScheme.setting.ColorSettingsPage;
import consulo.language.editor.highlight.SyntaxHighlighter;
import consulo.language.editor.highlight.SyntaxHighlighterFactory;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;

import java.util.Map;

@ExtensionImpl
public class HILColorPage implements ColorSettingsPage {
  private static final AttributesDescriptor[] descriptors = {
    new AttributesDescriptor(HCLLocalize.hilColorSettingsBracesOperatorsParentheses(), HILSyntaxHighlighter.TIL_PARENS),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsBracesOperatorsBraces(), HILSyntaxHighlighter.TIL_BRACES),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsBracesOperatorsBrackets(), HILSyntaxHighlighter.TIL_BRACKETS),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsBracesOperatorsComma(), HILSyntaxHighlighter.TIL_COMMA),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsBracesOperatorsOperationSign(), HILSyntaxHighlighter.TIL_OPERATOR),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsBracesOperatorsDot(), HILSyntaxHighlighter.TIL_DOT),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsNumber(), HILSyntaxHighlighter.TIL_NUMBER),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsString(), HILSyntaxHighlighter.TIL_STRING),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsKeyword(), HILSyntaxHighlighter.TIL_KEYWORD),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsIdentifier(), HILSyntaxHighlighter.TIL_IDENTIFIER),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsPredefinedScope(), HILSyntaxHighlighter.TIL_PREDEFINED_SCOPE),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsResourceTypeReference(), HILSyntaxHighlighter.TIL_RESOURCE_TYPE_REFERENCE),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsResourceInstanceReference(), HILSyntaxHighlighter.TIL_RESOURCE_INSTANCE_REFERENCE),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsPropertyReference(), HILSyntaxHighlighter.TIL_PROPERTY_REFERENCE),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsValidEscapeSequence(), HILSyntaxHighlighter.TIL_VALID_ESCAPE),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsInvalidEscapeSequence(), HILSyntaxHighlighter.TIL_INVALID_ESCAPE),
    new AttributesDescriptor(HCLLocalize.hilColorSettingsTemplateBackground(), HILSyntaxHighlighter.TEMPLATE_BACKGROUND)
  };

  private static final Map<String, TextAttributesKey> additional = Map.of(
    "rt", HILSyntaxHighlighter.TIL_RESOURCE_TYPE_REFERENCE,
    "ri", HILSyntaxHighlighter.TIL_RESOURCE_INSTANCE_REFERENCE,
    "pr", HILSyntaxHighlighter.TIL_PROPERTY_REFERENCE,
    "s", HILSyntaxHighlighter.TIL_PREDEFINED_SCOPE
  );

  @Override
  public SyntaxHighlighter getHighlighter() {
    return SyntaxHighlighterFactory.getSyntaxHighlighter(HILLanguage.INSTANCE, null, null);
  }

  @Override
  public String getDemoText() {
    return "${\"interpolation\".example.call(10, \"a\\n\\o\", \n" +
           "<s>var</s>.foo, <s>path</s>.module, 1 - 0 + (11 * 4) / 2 % 1, \n" +
           "\ttrue || !false, false && !true, true ? 1 : 2, null,\n" +
           "<rt>aws_instance</rt>.<ri>inst</ri>.<pr>availability_zone</pr>[0])}";
  }

  @Override
  public Map<String, TextAttributesKey> getAdditionalHighlightingTagToDescriptorMap() {
    return additional;
  }

  @Override
  public AttributesDescriptor[] getAttributeDescriptors() {
    return descriptors;
  }

  @Override
  public ColorDescriptor[] getColorDescriptors() {
    return ColorDescriptor.EMPTY_ARRAY;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HILLanguage.INSTANCE.getDisplayName();
  }
}
