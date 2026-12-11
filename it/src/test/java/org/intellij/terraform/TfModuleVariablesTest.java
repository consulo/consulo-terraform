// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform;

import consulo.it.CodeInsightTestFixture;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiReference;
import org.intellij.terraform.it.TfItTestUtil;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TfModuleVariablesTest extends TfModuleVariablesTestBase {
  public TfModuleVariablesTest() {
    super("terraform/variables/tf-modules-subdirs");
  }

  /**
   * No code vision headless (the "1 usage" lens is not checked); consulo-it can't run the RenameProcessor: the
   * variable and its references are renamed directly.
   */
  @Test
  public void testModuleVariableDeclarationRename(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    String path = "modules/fake_module/variables.tf";
    String text = myFiles.get("src/" + path);
    int varToRename = text.indexOf("fake_var_1");
    fixture.configureByText(path, text.substring(0, varToRename + 1) + "<caret>" + text.substring(varToRename + 1));
    PsiElement elementAtCaret = TfItTestUtil.getElementAtCaret(fixture);
    List<PsiReference> findUsages = TfItTestUtil.findUsages(elementAtCaret);

    assertEquals(1, findUsages.size());
    TfItTestUtil.rename(fixture, elementAtCaret, "new_fake_var_1");
    PsiFile main = TfItTestUtil.findFile(fixture, "src/main.tf");
    assertEquals("""
      module "main" {
        source = "./modules/fake_module"

        new_fake_var_1 = ""
        fake_var_2 = ""

        fake_var_4 = ""
      }

      module "this" {
        source    = "cloudposse/label/null"
        version   = "0.25.0"
        namespace = "em"
        stage     = "test-stage"
        name      = "test-name"
        delimiter = "-"
      }
      """.stripTrailing(), TfItTestUtil.getText(main).stripTrailing());
  }
}
