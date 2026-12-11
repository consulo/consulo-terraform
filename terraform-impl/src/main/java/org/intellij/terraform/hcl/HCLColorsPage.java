// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl;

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
public class HCLColorsPage implements ColorSettingsPage {

  private final AttributesDescriptor[] descriptors = new AttributesDescriptor[]{
    new AttributesDescriptor(HCLLocalize.hclColorSettingsBracesAndOperatorsBrackets(), HCLSyntaxHighlighter.HCL_BRACKETS),
    new AttributesDescriptor(HCLLocalize.hclColorSettingsBracesAndOperatorsBraces(), HCLSyntaxHighlighter.HCL_BRACES),
    new AttributesDescriptor(HCLLocalize.hclColorSettingsBracesAndOperatorsComma(), HCLSyntaxHighlighter.HCL_COMMA),
    new AttributesDescriptor(HCLLocalize.hclColorSettingsBracesAndOperatorsOperationSign(), HCLSyntaxHighlighter.HCL_OPERATION_SIGN),

    new AttributesDescriptor(HCLLocalize.hclColorSettingsNumber(), HCLSyntaxHighlighter.HCL_NUMBER),
    new AttributesDescriptor(HCLLocalize.hclColorSettingsKeyword(), HCLSyntaxHighlighter.HCL_KEYWORD),
    new AttributesDescriptor(HCLLocalize.hclColorSettingsIdentifier(), HCLSyntaxHighlighter.HCL_IDENTIFIER),

    new AttributesDescriptor(HCLLocalize.hclColorSettingsCommentsLineComment(), HCLSyntaxHighlighter.HCL_LINE_COMMENT),
    new AttributesDescriptor(HCLLocalize.hclColorSettingsCommentsBlockComment(), HCLSyntaxHighlighter.HCL_BLOCK_COMMENT),

    new AttributesDescriptor(HCLLocalize.hclColorSettingsPropertyName(), HCLSyntaxHighlighter.HCL_PROPERTY_KEY),

    new AttributesDescriptor(HCLLocalize.hclColorSettingsBlockOnlyNameType(), HCLSyntaxHighlighter.HCL_BLOCK_NAME_KEY),
    new AttributesDescriptor(HCLLocalize.hclColorSettingsBlockFirstType(), HCLSyntaxHighlighter.HCL_BLOCK_FIRST_TYPE_KEY),
    new AttributesDescriptor(HCLLocalize.hclColorSettingsBlockSecondType(), HCLSyntaxHighlighter.HCL_BLOCK_SECOND_TYPE_KEY),
    new AttributesDescriptor(HCLLocalize.hclColorSettingsBlockOtherTypes(), HCLSyntaxHighlighter.HCL_BLOCK_OTHER_TYPES_KEY),
    new AttributesDescriptor(HCLLocalize.hclColorSettingsBlockName(), HCLSyntaxHighlighter.HCL_BLOCK_NAME_KEY),

    new AttributesDescriptor(HCLLocalize.hclColorSettingsStringText(), HCLSyntaxHighlighter.HCL_STRING),
    new AttributesDescriptor(HCLLocalize.hclColorSettingsStringValidEscapeSequence(), HCLSyntaxHighlighter.HCL_VALID_ESCAPE),
    new AttributesDescriptor(HCLLocalize.hclColorSettingsStringInvalidEscapeSequence(), HCLSyntaxHighlighter.HCL_INVALID_ESCAPE)
  };

  private final Map<String, TextAttributesKey> additional = Map.of(
    "pk", HCLSyntaxHighlighter.HCL_PROPERTY_KEY,
    "bt1", HCLSyntaxHighlighter.HCL_BLOCK_FIRST_TYPE_KEY,
    "bt2", HCLSyntaxHighlighter.HCL_BLOCK_SECOND_TYPE_KEY,
    "btO", HCLSyntaxHighlighter.HCL_BLOCK_OTHER_TYPES_KEY,
    "bn", HCLSyntaxHighlighter.HCL_BLOCK_NAME_KEY,
    "bon", HCLSyntaxHighlighter.HCL_BLOCK_ONLY_NAME_KEY
  );

  @Override
  public SyntaxHighlighter getHighlighter() {
    return SyntaxHighlighterFactory.getSyntaxHighlighter(HCLLanguage.INSTANCE, null, null);
  }

  @Override
  public String getDemoText() {
    return """
      /*
        Here's simple HCL code to show you syntax highlighter.
        Suggestions are welcome at https://github.com/VladRassokhin/intellij-hcl/issues
      */
      <pk>name</pk> = value
      // Simple single line comment
      <bt1>block</bt1> <bt2>with</bt2> <btO>five</btO> <btO>types</btO> <btO>and</btO> <bn>'name'</bn> {
        <pk>array</pk> = [ 'a', 100, "b", 10.5e-42, true, false ]
        <pk>empty_array</pk> = []
        <pk>empty_object</pk> = {}
        # Yet another comment style
        <pk>strings</pk> = {
          <pk>"something"</pk> = "\\"Quoted Yep!\\""
          <pk>bad</pk> = "Invalid escaping:\\c"
          <pk>'good'</pk> = "Valid escaping:\\"\\n\\"\\"
        }
      }
      <bon>block_with_only_one_name</bon> {
      }
      """;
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
    return HCLLanguage.INSTANCE.getDisplayName();
  }
}
