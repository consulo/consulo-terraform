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
package org.intellij.terraform.config.formatter;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.codeStyle.property.CodeStyleDescription;
import consulo.language.codeStyle.property.CodeStylePage;
import consulo.language.codeStyle.property.LanguageCodeStyleProvider;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.language.codeStyle.property.StandardCodeStylePages;
import consulo.language.codeStyle.property.StandardIndents;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.config.TerraformLanguage;
import org.intellij.terraform.hcl.formatter.HclCodeStyle;

/**
 * @author VISTALL
 * @since 2026-12-28
 */
@ExtensionImpl
public class TfCodeStyleProvider implements LanguageCodeStyleProvider {
    @Override
    public Language getLanguage() {
        return TerraformLanguage.INSTANCE;
    }

    @Override
    public void describe(CodeStyleDescription description) {
        description.group(HclCodeStyle.GROUP);
        description.defaults().set(StandardCodeStyle.INDENT_SIZE, 2);

        description.indents(StandardIndents.SMART);
        description.page(StandardCodeStylePages.INDENTS).sample(HCLLocalize.codestyleSample(), TerraformFileType.INSTANCE);

        CodeStylePage spaces = description.page(StandardCodeStylePages.SPACES)
            .sample(HCLLocalize.codestyleSample(), TerraformFileType.INSTANCE);
        spaces.section(StandardCodeStyle.SPACE_AROUND_ASSIGNMENT_OPERATORS.getSection())
            .add(StandardCodeStyle.SPACE_AROUND_ASSIGNMENT_OPERATORS, HCLLocalize.hclCodeStyleSettingsEquals());
        spaces.section(StandardCodeStyle.SPACE_WITHIN_BRACES.getSection())
            .add(StandardCodeStyle.SPACE_WITHIN_BRACES, HCLLocalize.hclCodeStyleSettingsBraces())
            .add(StandardCodeStyle.SPACE_WITHIN_BRACKETS);
        spaces.add(
            StandardCodeStyle.SPACE_BEFORE_COMMA,
            StandardCodeStyle.SPACE_AFTER_COMMA
        );

        description.page(StandardCodeStylePages.BLANK_LINES)
            .sample(HCLLocalize.codestyleSample(), TerraformFileType.INSTANCE)
            .add(StandardCodeStyle.KEEP_BLANK_LINES_IN_CODE);

        description.page(StandardCodeStylePages.WRAPPING)
            .sample(HCLLocalize.codestyleWrapping(), TerraformFileType.INSTANCE)
            .add(
                StandardCodeStyle.RIGHT_MARGIN,
                StandardCodeStyle.WRAP_LONG_LINES,
                StandardCodeStyle.KEEP_LINE_BREAKS,
                HclCodeStyle.ARRAY_WRAPPING,
                HclCodeStyle.OBJECT_WRAPPING,
                HclCodeStyle.PROPERTY_ALIGNMENT
            );

        description.page(StandardCodeStylePages.CODE_GENERATION)
            .add(
                HclCodeStyle.IMPORT_PROVIDERS_AUTOMATICALLY,
                HclCodeStyle.LINE_COMMENTER_CHARACTER
            );
    }
}
