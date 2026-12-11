package com.intellij.terraform.template;

import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.terraform.localize.TftplLocalize;
import com.intellij.terraform.template.editor.MaybeTfTemplateInspection;
import com.intellij.terraform.template.editor.TfUnselectedDataLanguageInspection;
import org.intellij.terraform.it.hil.HilItTestUtil;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(HeadlessProjectExtension.class)
public class TftplHighlightingTest {
  private static void setUp(CodeInsightTestFixture fixture) {
    HilItTestUtil.enableInspections(fixture, TfUnselectedDataLanguageInspection.class, MaybeTfTemplateInspection.class);
  }

  @Test
  public void testDetectUnselectedDataLanguage(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    String errorMessage = TftplLocalize.inspectionUnselectedDataLanguageName().get();
    fixture.configureByText("test.tftpl", """
      %%{if condition}<warning descr="%s">
        Hello world!
      </warning>%%{endif}""".formatted(errorMessage));
    HilItTestUtil.checkHighlighting(fixture, true, false, true);
  }

  @Test
  @Disabled("the JSON plugin (consulo.json) is not on the test classpath (the template is a .json file with JSON parser "
            + "errors), and the association fix needs an editor")
  public void testDetectTemplateWithCustomExtension(CodeInsightTestFixture fixture) throws Exception {
  }
}
