// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.formatter;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.codeStyle.CommonCodeStyleSettings;
import consulo.language.codeStyle.setting.CodeStyleSettingsCustomizable;
import consulo.language.codeStyle.setting.IndentOptionsEditor;
import consulo.language.codeStyle.setting.LanguageCodeStyleSettingsProvider;
import consulo.language.codeStyle.ui.setting.SmartIndentOptionsEditor;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.hcl.HCLLanguage;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class HclLanguageCodeStyleSettingsProvider extends LanguageCodeStyleSettingsProvider {
  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }

  @Override
  public @Nullable String getCodeSample(SettingsType settingsType) {
    return HclLanguageCodeStyleSettingsProviderKt.SAMPLE;
  }

  @Override
  public @Nullable IndentOptionsEditor getIndentOptionsEditor() {
    return new SmartIndentOptionsEditor();
  }

  @Override
  public @Nullable CommonCodeStyleSettings getDefaultCommonSettings() {
    CommonCodeStyleSettings commonSettings = new CommonCodeStyleSettings(getLanguage());
    customizeDefaults(commonSettings, commonSettings.initIndentOptions());
    return commonSettings;
  }

  protected void customizeDefaults(CommonCodeStyleSettings commonSettings, CommonCodeStyleSettings.IndentOptions indentOptions) {
    indentOptions.INDENT_SIZE = 2;
    // LINE_COMMENT_ADD_SPACE_IN_SUPPRESSION = true: the option is not available in the platform
  }

  @Override
  public void customizeSettings(CodeStyleSettingsCustomizable consumer, SettingsType settingsType) {
    switch (settingsType) {
      case SPACING_SETTINGS -> {
        consumer.showStandardOptions("SPACE_WITHIN_BRACKETS", "SPACE_WITHIN_BRACES", "SPACE_AFTER_COMMA", "SPACE_BEFORE_COMMA",
                                     "SPACE_AROUND_ASSIGNMENT_OPERATORS");
        consumer.renameStandardOption("SPACE_WITHIN_BRACES", HCLLocalize.hclCodeStyleSettingsBraces().get());
        consumer.renameStandardOption("SPACE_AROUND_ASSIGNMENT_OPERATORS", HCLLocalize.hclCodeStyleSettingsEquals().get());
      }
      case BLANK_LINES_SETTINGS -> consumer.showStandardOptions("KEEP_BLANK_LINES_IN_CODE");
      case WRAPPING_AND_BRACES_SETTINGS -> {
        consumer.showStandardOptions("RIGHT_MARGIN", "KEEP_LINE_BREAKS", "WRAP_LONG_LINES");
        consumer.showCustomOption(HclCodeStyleSettings.class, "ARRAY_WRAPPING", HCLLocalize.hclCodeStyleSettingsArrays().get(), null,
                                  CodeStyleSettingsCustomizable.WRAP_OPTIONS,
                                  CodeStyleSettingsCustomizable.WRAP_VALUES);
        consumer.showCustomOption(HclCodeStyleSettings.class, "OBJECT_WRAPPING", HCLLocalize.hclCodeStyleSettingsObjects().get(), null,
                                  CodeStyleSettingsCustomizable.WRAP_OPTIONS,
                                  CodeStyleSettingsCustomizable.WRAP_VALUES);
      }
      default -> {
      }
    }
  }
}
