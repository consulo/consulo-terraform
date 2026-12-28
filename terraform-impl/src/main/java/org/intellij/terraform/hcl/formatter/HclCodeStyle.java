// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.formatter;

import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.WrapType;
import consulo.language.codeStyle.localize.CodeStyleLocalize;
import consulo.language.codeStyle.property.CodeStyleChoice;
import consulo.language.codeStyle.property.CodeStyleChoices;
import consulo.language.codeStyle.property.CodeStyleProperty;
import consulo.language.codeStyle.property.CodeStylePropertyGroup;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.TerraformLanguage;

import java.util.List;

/**
 * The options HCL and Terraform have beside the standard ones.
 */
public final class HclCodeStyle {
  public static final CodeStylePropertyGroup GROUP = CodeStylePropertyGroup.create(TerraformLanguage.INSTANCE.getID());

  public static final CodeStyleProperty<WrapType> ARRAY_WRAPPING = GROUP.choice("ARRAY_WRAPPING", CodeStyleChoices.WRAP)
    .title(HCLLocalize.hclCodeStyleSettingsArrays())
    .section(HCLLocalize.hclCodeStyleSettingsArrays())
    .defaultValue(WrapType.NORMAL)
    .build();

  public static final CodeStyleProperty<WrapType> OBJECT_WRAPPING = GROUP.choice("OBJECT_WRAPPING", CodeStyleChoices.WRAP)
    .title(HCLLocalize.hclCodeStyleSettingsObjects())
    .section(HCLLocalize.hclCodeStyleSettingsObjects())
    .defaultValue(WrapType.NORMAL)
    .build();

  private static final List<CodeStyleChoice<PropertyAlignment>> ALIGNMENTS = List.of(
    new CodeStyleChoice<>(PropertyAlignment.DO_NOT_ALIGN, "do_not_align", HCLLocalize.codeStyleAlignPropertiesDoNotAlign()),
    new CodeStyleChoice<>(PropertyAlignment.ON_VALUE, "on_value", HCLLocalize.codeStyleAlignPropertiesOnValue()),
    new CodeStyleChoice<>(PropertyAlignment.ON_EQUALS, "on_equals", HCLLocalize.codeStyleAlignPropertiesOnEquals())
  );

  public static final CodeStyleProperty<PropertyAlignment> PROPERTY_ALIGNMENT = GROUP.choice("PROPERTY_ALIGNMENT", ALIGNMENTS)
    .title(HCLLocalize.codeStyleAlignPropertiesTitle())
    .section(HCLLocalize.codeStyleAlignPropertiesTitle())
    .defaultValue(PropertyAlignment.ON_EQUALS)
    .build();

  private static final List<CodeStyleChoice<LineCommenterPrefix>> LINE_COMMENTERS = List.of(
    new CodeStyleChoice<>(LineCommenterPrefix.DOUBLE_SLASHES, "double_slashes", HCLLocalize.codeStyleLineCommenterDoubleSlashes()),
    new CodeStyleChoice<>(LineCommenterPrefix.POUND_SIGN, "pound_sign", HCLLocalize.codeStyleLineCommenterPoundSign())
  );

  public static final CodeStyleProperty<LineCommenterPrefix> LINE_COMMENTER_CHARACTER =
    GROUP.choice("LINE_COMMENTER_CHARACTER", LINE_COMMENTERS)
      .title(HCLLocalize.codeStyleLineCommenterCharacterTitle())
      .section(CodeStyleLocalize.titleNamingCommentCode())
      .defaultValue(LineCommenterPrefix.POUND_SIGN)
      .build();

  public static final CodeStyleProperty<Boolean> IMPORT_PROVIDERS_AUTOMATICALLY = GROUP.bool("IMPORT_PROVIDERS_AUTOMATICALLY")
    .title(HCLLocalize.codeStyleImportProviderAutomatically())
    .defaultValue(true)
    .build();

  private HclCodeStyle() {
  }

  /**
   * The values of the options of this class. They belong to Terraform, a plain HCL file uses the same ones.
   */
  public static CodeStyleValues getValues(CodeStyleSettings settings) {
    return settings.getValues(TerraformLanguage.INSTANCE);
  }
}
