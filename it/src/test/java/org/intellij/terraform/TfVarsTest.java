// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform;

import consulo.application.ReadAction;
import consulo.application.WriteAction;
import consulo.content.base.ExcludedContentFolderTypeProvider;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.it.HeadlessProjects;
import consulo.language.editor.inspection.InspectionTool;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiReference;
import consulo.module.content.ModuleRootManager;
import consulo.module.content.layer.ContentEntry;
import consulo.module.content.layer.ModifiableRootModel;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.config.inspection.TfDuplicatedVariableInspection;
import org.intellij.terraform.config.inspection.TfVARSIncorrectElementInspection;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.local.TfLocalSchemaServiceKt;
import org.intellij.terraform.hil.inspection.HILUnresolvedReferenceInspection;
import org.intellij.terraform.it.TfItTestUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The files of the original tests are created in the source root ({@code src/}).
 */
@ExtendWith(HeadlessProjectExtension.class)
public class TfVarsTest {
  private static final String TERRAFORM_LOCK_FILE_NAME = TfLocalSchemaServiceKt.TERRAFORM_LOCK_FILE_NAME;

  @Test
  public void testSameDir(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, TfVARSIncorrectElementInspection.class);
    fixture.configureByText("simple.tf", """
      variable "foo" {
        default = "42"
        type = "string"
      }
      variable "baz" {
        type = "map"
      }
      """);
    TfItTestUtil.configureAndCheck(fixture, "local.tfvars", """
      foo = "9000"
      baz = <warning descr="Incorrect variable value type. Expected: 'map'">1</warning>
      <warning descr="Undefined variable 'bar'">bar</warning> = 0
      """);
  }

  @Test
  public void testHCLModule(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, TfVARSIncorrectElementInspection.class);
    PsiFile file = fixture.configureByText("simple.HCL", """
      variable "foo" {
        default = "42"
        type = "string"
      }
      variable "baz" {
        type = "map"
      }
      """);
    ReadAction.run(() -> assertEquals(Module.getModule(file).getModuleRoot(), file.getContainingDirectory()));
  }

  /**
   * consulo-it can't run the RenameProcessor: the variable and its references are renamed directly.
   */
  @Test
  public void testFindUsagesAndRename(CodeInsightTestFixture fixture) throws Exception {
    PsiFile tfvars = fixture.configureByText("local.tfvars", """
      foo = "9000"
      baz = 1
      """);
    PsiFile file = fixture.configureByText("simple.tf", """
      variable "fo<caret>o" {
        default = "42"
        type = "string"
      }
      variable "baz" {
        type = "map"
      }
      """);
    PsiElement elementAtCaret = TfItTestUtil.getElementAtCaret(fixture);
    List<PsiReference> usages = TfItTestUtil.findUsages(elementAtCaret);
    assertEquals(1, usages.size());
    TfItTestUtil.rename(fixture, elementAtCaret, "newFoo");
    assertEquals("""
      variable "newFoo" {
        default = "42"
        type = "string"
      }
      variable "baz" {
        type = "map"
      }
      """, TfItTestUtil.getText(file));
    assertEquals("""
      newFoo = "9000"
      baz = 1
      """, TfItTestUtil.getText(tfvars));
  }

  @Test
  public void testDifferentDirsWithLock(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, TfVARSIncorrectElementInspection.class);
    fixture.configureByText(TERRAFORM_LOCK_FILE_NAME, "");

    fixture.configureByText("simple.tf", """
      variable "foo" {
        default = "42"
        type = "string"
      }
      variable "baz" {
        type = "map"
      }
      """);

    String fileName = "dir/prod/prod.tfvars";
    TfItTestUtil.configureAndCheck(fixture, fileName, """
      foo = "9000"
      baz = <warning descr="Incorrect variable value type. Expected: 'map'">1</warning>
      <warning descr="Undefined variable 'bar'">bar</warning> = 0
      """);
  }

  @Test
  public void testNoDifferentDirsDuplicates(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, TfDuplicatedVariableInspection.class);
    configureByTextInDir(fixture, "dir1/" + TERRAFORM_LOCK_FILE_NAME, "");

    configureByTextInDir(fixture, "dir1/samedir1.tf", """
      variable "foo" {
        default = "42"
        type = "string"
      }
      """);

    TfItTestUtil.configureAndCheck(fixture, "dir1/samedir2.tf", """
      <error descr="Variable 'foo' declared multiple times">variable "foo" {
        default = "42"
        type = "string"
      }</error>
      """);

    TfItTestUtil.configureAndCheck(fixture, "dir2/file.tf", """
      variable "foo" {
        default = "42"
        type = "string"
      }
      """);
  }

  /**
   * The completion part is not ported (consulo-it has no completion).
   */
  @Test
  public void testCompletionFromMultipleSources(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, TfVARSIncorrectElementInspection.class);
    fixture.configureByText(TERRAFORM_LOCK_FILE_NAME, "");

    fixture.configureByText("simple.tf", """
      variable "foo1" {
        default = "42"
        type = "string"
      }
      variable "baz1" {
        type = "map"
      }
      """);

    configureByTextInDir(fixture, "dir/prod/another.tf", """
      variable "foo2" {
        default = "42"
        type = "string"
      }
      variable "baz2" {
        type = "map"
      }
      """);

    String fileName = "dir/prod/prod.tfvars";
    TfItTestUtil.configureAndCheck(fixture, fileName, """
      <caret>
      """);
  }

  /**
   * Consulo has no exclude patterns of content entries: the file is in an excluded folder instead.
   */
  @Test
  public void testUnresolvedVarsNoIndex(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, HILUnresolvedReferenceInspection.class);

    PsiFile placeholder = fixture.addFileToProject("src/unindexed/placeholder.txt", "");
    VirtualFile excluded = ReadAction.compute(() -> Objects.requireNonNull(placeholder.getVirtualFile().getParent()));
    fixture.getProject().getUIAccess().giveAndWait(() -> WriteAction.run(() -> {
      ModifiableRootModel rootModel = ModuleRootManager.getInstance(fixture.getModule()).getModifiableModel();
      ContentEntry entry = rootModel.getContentEntries()[0];
      entry.addFolder(excluded, ExcludedContentFolderTypeProvider.getInstance());
      rootModel.commit();
    }));
    HeadlessProjects.awaitIdle(fixture.getProject());

    TfItTestUtil.configureAndCheck(fixture, "unindexed/unindexed.tf", """
      variable "test_var1" {
        default = ""
      }

      locals = {
        test = var.test_var1
        test2 = var.<error descr="Unresolved reference test_var2">test_var2</error>
      }
      """);
  }

  private static void configureByTextInDir(CodeInsightTestFixture fixture, String fileName, String text) throws Exception {
    fixture.addFileToProject("src/" + fileName, text);
  }

  static void noInspections(CodeInsightTestFixture fixture) {
    TfItTestUtil.enableInspections(fixture, List.<Class<? extends InspectionTool>>of());
  }
}
