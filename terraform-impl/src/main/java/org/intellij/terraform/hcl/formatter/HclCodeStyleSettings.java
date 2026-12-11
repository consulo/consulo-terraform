// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.formatter;

import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.CommonCodeStyleSettings;
import consulo.language.codeStyle.CustomCodeStyleSettings;

@SuppressWarnings("PropertyName")
public class HclCodeStyleSettings extends CustomCodeStyleSettings {
  public PropertyAlignment PROPERTY_ALIGNMENT = PropertyAlignment.ON_EQUALS;

  public LineCommenterPrefix LINE_COMMENTER_CHARACTER = LineCommenterPrefix.POUND_SIGN;

  public boolean RUN_TF_FMT_ON_REFORMAT = true;

  public boolean IMPORT_PROVIDERS_AUTOMATICALLY = true;

  public int OBJECT_WRAPPING = CommonCodeStyleSettings.WRAP_AS_NEEDED;

  public int ARRAY_WRAPPING = CommonCodeStyleSettings.WRAP_AS_NEEDED;

  public HclCodeStyleSettings(String languageId, CodeStyleSettings container) {
    super(languageId, container);
  }
}
