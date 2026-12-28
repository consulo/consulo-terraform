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
package org.intellij.terraform.config;

import consulo.application.ReadAction;
import consulo.application.WriteAction;
import consulo.application.internal.TransferredWriteActionService;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.CodeStyleSettingsManager;
import consulo.language.codeStyle.WrapType;
import consulo.language.codeStyle.internal.state.CodeStyleSchemeState;
import consulo.language.codeStyle.internal.state.CodeStyleXml;
import consulo.language.codeStyle.property.CodeStyleDescription;
import consulo.language.codeStyle.property.CodeStyleProperty;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import consulo.undoRedo.CommandProcessor;
import consulo.util.jdom.JDOMUtil;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.formatter.HclCodeStyle;
import org.intellij.terraform.hcl.formatter.LineCommenterPrefix;
import org.intellij.terraform.hcl.formatter.PropertyAlignment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.StringReader;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The code style of Terraform and HCL, from the saved state to the formatted text.
 *
 * @author VISTALL
 * @since 2026-12-28
 */
@ExtendWith(HeadlessProjectExtension.class)
public class TerraformCodeStyleTest {
    /**
     * As the versions before the properties have written it, with an option which is gone.
     */
    private static final String OLD_XML = """
        <value version="173">
          <HCL-Terraform>
            <option name="RUN_TF_FMT_ON_REFORMAT" value="false" />
            <option name="IMPORT_PROVIDERS_AUTOMATICALLY" value="false" />
            <option name="ARRAY_WRAPPING" value="5" />
          </HCL-Terraform>
          <codeStyleSettings language="HCL">
            <option name="SPACE_WITHIN_BRACKETS" value="true" />
          </codeStyleSettings>
          <codeStyleSettings language="HCL-Terraform">
            <option name="SPACE_AFTER_COMMA" value="false" />
            <indentOptions>
              <option name="INDENT_SIZE" value="3" />
            </indentOptions>
          </codeStyleSettings>
        </value>
        """;

    private static final String ALIGNED = """
        resource "a" "b" {
          ami           = "x"
          instance_type = "y"
        }
        """;

    private static final String NOT_ALIGNED = """
        resource "a" "b" {
          ami = "x"
          instance_type = "y"
        }
        """;

    private static int ourFileCount;

    @Test
    public void oldSettingsAreRead() throws Exception {
        CodeStyleSettings settings = new CodeStyleSettings();
        settings.loadState(CodeStyleXml.readScheme(JDOMUtil.load(new StringReader(OLD_XML))));
        CodeStyleValues values = settings.getValues(TerraformLanguage.INSTANCE);
        assertThat(values.get(HclCodeStyle.IMPORT_PROVIDERS_AUTOMATICALLY)).isFalse();
        assertThat(values.get(HclCodeStyle.ARRAY_WRAPPING)).isEqualTo(WrapType.CHOP_DOWN_IF_LONG);
        assertThat(values.get(HclCodeStyle.OBJECT_WRAPPING)).as("a default of the property").isEqualTo(WrapType.NORMAL);
        assertThat(values.get(StandardCodeStyle.SPACE_AFTER_COMMA)).isFalse();
        assertThat(values.get(StandardCodeStyle.SPACE_WITHIN_BRACKETS)).as("the one of HCL").isFalse();
        assertThat(values.get(StandardCodeStyle.INDENT_SIZE)).isEqualTo(3);

        CodeStyleValues hclValues = settings.getValues(HCLLanguage.INSTANCE);
        assertThat(hclValues.get(StandardCodeStyle.SPACE_WITHIN_BRACKETS)).isTrue();
        assertThat(hclValues.get(StandardCodeStyle.INDENT_SIZE)).as("a default of the language").isEqualTo(2);

        CodeStyleSchemeState state = settings.getState();
        assertThat(state.xml).as("nothing is left as xml").isNull();
        CodeStyleSettings again = new CodeStyleSettings();
        again.loadState(state);
        assertThat(again).isEqualTo(settings);
    }

    /**
     * The versions before the properties have not saved these two at all.
     */
    @Test
    public void choicesOfOwnTypesAreSaved() {
        CodeStyleSettings settings = new CodeStyleSettings();
        CodeStyleValues values = HclCodeStyle.getValues(settings);
        values.set(HclCodeStyle.PROPERTY_ALIGNMENT, PropertyAlignment.ON_VALUE);
        values.set(HclCodeStyle.LINE_COMMENTER_CHARACTER, LineCommenterPrefix.DOUBLE_SLASHES);

        CodeStyleSettings again = new CodeStyleSettings();
        again.loadState(settings.getState());
        assertThat(HclCodeStyle.getValues(again).get(HclCodeStyle.PROPERTY_ALIGNMENT)).isEqualTo(PropertyAlignment.ON_VALUE);
        assertThat(HclCodeStyle.getValues(again).get(HclCodeStyle.LINE_COMMENTER_CHARACTER))
            .isEqualTo(LineCommenterPrefix.DOUBLE_SLASHES);
    }

    @Test
    public void nothingIsWrittenForDefaults() {
        CodeStyleSchemeState state = new CodeStyleSettings().getState();
        assertThat(state.getGroup("HCL-Terraform")).isNull();
        assertThat(state.getLanguage("HCL-Terraform")).isNull();
        assertThat(state.getLanguage("HCL")).isNull();
    }

    @Test
    public void onlyTerraformHasPages() {
        assertThat(CodeStyleDescription.forLanguage(TerraformLanguage.INSTANCE).getPages()).isNotEmpty();
        assertThat(CodeStyleDescription.forLanguage(HCLLanguage.INSTANCE).getPages()).isEmpty();
    }

    /**
     * Options which are on the page, and what they do.
     */
    static Stream<Arguments> options() {
        return Stream.of(
            Arguments.of("PROPERTY_ALIGNMENT", "do_not_align", ALIGNED, NOT_ALIGNED),
            Arguments.of("PROPERTY_ALIGNMENT", "on_value", ALIGNED, """
                resource "a" "b" {
                  ami =           "x"
                  instance_type = "y"
                }
                """),
            Arguments.of("INDENT_SIZE", "4", ALIGNED, """
                resource "a" "b" {
                    ami           = "x"
                    instance_type = "y"
                }
                """),
            Arguments.of("SPACE_AROUND_ASSIGNMENT_OPERATORS", "false", """
                resource "a" "b" {
                  ami = "x"
                }
                """, """
                resource "a" "b" {
                  ami="x"
                }
                """),
            Arguments.of("SPACE_WITHIN_BRACKETS", "true", """
                resource "a" "b" {
                  ids = ["x", "y"]
                }
                """, """
                resource "a" "b" {
                  ids = [ "x", "y" ]
                }
                """),
            Arguments.of("SPACE_AFTER_COMMA", "false", """
                resource "a" "b" {
                  ids = ["x", "y"]
                }
                """, """
                resource "a" "b" {
                  ids = ["x","y"]
                }
                """),
            Arguments.of("SPACE_BEFORE_COMMA", "true", """
                resource "a" "b" {
                  ids = ["x", "y"]
                }
                """, """
                resource "a" "b" {
                  ids = ["x" , "y"]
                }
                """),
            Arguments.of("ARRAY_WRAPPING", "split_into_lines", """
                resource "a" "b" {
                  ids = ["x", "y"]
                }
                """, """
                resource "a" "b" {
                  ids = [
                    "x",
                    "y"
                  ]
                }
                """)
        );
    }

    @ParameterizedTest(name = "{0}={1}")
    @MethodSource("options")
    public void optionIsUsed(String name, String value, String before, String after, CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = new CodeStyleSettings();
        assertThat(format(fixture, "tf", before, settings)).as("with the defaults").isEqualTo(before);

        CodeStyleProperty<?> property = HclCodeStyle.GROUP.findProperty(name);
        if (property == null) {
            property = StandardCodeStyle.GROUP.findProperty(name);
        }
        assertThat(property).as(name).isNotNull();
        assertThat(property.setFromText(settings.getValues(TerraformLanguage.INSTANCE), value)).as(value).isTrue();
        assertThat(isOnPage(property)).as("on a page").isTrue();
        assertThat(format(fixture, "tf", before, settings)).isEqualTo(after);
    }

    /**
     * A plain HCL file has no page, the options both have come from the one of Terraform.
     */
    @Test
    public void hclUsesTheOptionsOfTerraform(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = new CodeStyleSettings();
        assertThat(format(fixture, "hcl", NOT_ALIGNED, settings)).as("with the defaults").isEqualTo(ALIGNED);

        settings.getValues(TerraformLanguage.INSTANCE).set(HclCodeStyle.PROPERTY_ALIGNMENT, PropertyAlignment.DO_NOT_ALIGN);
        assertThat(format(fixture, "hcl", ALIGNED, settings)).isEqualTo(NOT_ALIGNED);
    }

    private static boolean isOnPage(CodeStyleProperty<?> property) {
        return CodeStyleDescription.forLanguage(TerraformLanguage.INSTANCE).getPages().stream()
            .flatMap(page -> page.getSections().stream())
            .flatMap(section -> section.getRows().stream())
            .anyMatch(row -> row.property() == property);
    }

    private static String format(
        CodeInsightTestFixture fixture,
        String extension,
        String text,
        CodeStyleSettings settings
    ) throws Exception {
        Project project = fixture.getProject();
        PsiFile file = fixture.addFileToProject("src/f" + ourFileCount++ + "/dune." + extension, text);
        CodeStyleSettingsManager manager = CodeStyleSettingsManager.getInstance(project);
        manager.setTemporarySettings(settings);
        try {
            WriteAction.run(() -> project.getApplication()
                .getInstance(TransferredWriteActionService.class)
                .runOnEdtWithTransferredWriteActionAndWait(() -> CommandProcessor.getInstance().newCommand().project(project)
                    .run(() -> CodeStyleManager.getInstance(project).reformatText(file, 0, file.getTextLength()))));
        }
        finally {
            manager.dropTemporarySettings();
        }
        return ReadAction.compute(() -> PsiDocumentManager.getInstance(project).getDocument(file).getText());
    }
}
