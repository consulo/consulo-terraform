// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.refactoring;

import consulo.application.ReadAction;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.editor.refactoring.rename.RenameUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import org.intellij.terraform.config.psi.TfElementGenerator;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hil.psi.ILElementGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.fail;

@ExtendWith(HeadlessProjectExtension.class)
public class TfRenameRefactoringTest {

  @Test
  public void testNewIdentifierNames(CodeInsightTestFixture fixture) {
    Project project = fixture.getProject();
    ReadAction.run(() -> {
      final TfElementGenerator generator = new TfElementGenerator(project);
      final PsiElement element = generator.createIdentifier("origin");

      doTestNameValidness(element, "origin", true);
      doTestNameValidness(element, "with-hyphen", true);
      doTestNameValidness(element, "with_underscore", true);
      doTestNameValidness(element, "_with_leading_underscore", true);

      doTestNameValidness(element, "with.dot", false);
      doTestNameValidness(element, "with*star", false);
      doTestNameValidness(element, "0a", false);
      doTestNameValidness(element, "*", false);
    });
  }

  @Test
  public void testNewStringLiteralsNames(CodeInsightTestFixture fixture) {
    Project project = fixture.getProject();
    ReadAction.run(() -> {
      final TfElementGenerator generator = new TfElementGenerator(project);
      final PsiElement element = generator.createStringLiteral("origin", '\"');

      doTestNameValidness(element, "origin", true);
      doTestNameValidness(element, "with-hyphen", true);
      doTestNameValidness(element, "with*star", true);
      doTestNameValidness(element, "with.dot", true);
      doTestNameValidness(element, "with_underscore", true);
      doTestNameValidness(element, "_with_leading_underscore", true);

      doTestNameValidness(element, "0a", true);
      doTestNameValidness(element, "*", true);

      doTestNameValidness(element, "with\"quote", false);
      doTestNameValidness(element, "with'different'quote", true);
    });
  }

  @Test
  public void testNewILVariableNames(CodeInsightTestFixture fixture) {
    Project project = fixture.getProject();
    ReadAction.run(() -> {
      final ILElementGenerator generator = new ILElementGenerator(project);
      final PsiElement element = generator.createILVariable("origin");

      doTestNameValidness(element, "origin", true);
      doTestNameValidness(element, "with-hyphen", true);
      doTestNameValidness(element, "with*star", true);
      doTestNameValidness(element, "with_underscore", true);
      doTestNameValidness(element, "_with_leading_underscore", true);
      doTestNameValidness(element, "0a", true);

      doTestNameValidness(element, "with.dot", false);
      doTestNameValidness(element, "*", false);
    });
  }

  @Test
  public void testNewTerraformResourceNames(CodeInsightTestFixture fixture) {
    Project project = fixture.getProject();
    ReadAction.run(() -> {
      final TfElementGenerator generator = new TfElementGenerator(project);
      PsiFile file = generator.createDummyFile("resource null_resource \"name\" {}");
      HCLBlock element = (HCLBlock) file.getFirstChild();

      doTestNameValidness(element, "origin", true);
      doTestNameValidness(element, "with-hyphen", true);
      doTestNameValidness(element, "with_underscore", true);
      doTestNameValidness(element, "_with_leading_underscore", true);

      doTestNameValidness(element, "0a", false);
      doTestNameValidness(element, "-with-leading-hyphen", false);
      doTestNameValidness(element, "with*star", false);
      doTestNameValidness(element, "with\"quote", false);
      doTestNameValidness(element, "with'quote", false);
      doTestNameValidness(element, "with.dot", false);
      doTestNameValidness(element, "*", false);
    });
  }

  private static void doTestNameValidness(PsiElement element, String newName, boolean valid) {
    final boolean actual = RenameUtil.isValidName(element.getProject(), element, newName);
    if (actual != valid) {
      if (valid) {
        fail("Name \"" + newName + "\" expected to be valid");
      }
      else {
        fail("Name \"" + newName + "\" expected to be invalid");
      }
    }
  }
}
