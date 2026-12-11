// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import consulo.application.ReadAction;
import consulo.document.util.FileContentUtilCore;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.file.light.LightVirtualFile;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.it.TfItTestUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@ExtendWith(HeadlessProjectExtension.class)
public class GetContainingFileTest {
  @Test
  public void testDetectPhysicalFile(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("main.tf", """
      resource "exa<caret>mple" "example" {
        for_each = {
        for index, vm in local.virtual_machines :
        vm.name => vm
        }
        name       = each.value.name
        ip_address = each.value.ip_address
      }
      """);
    PsiElement elementAtCaret = TfItTestUtil.getElementAtCaret(fixture);
    PsiFile containingFile = ReadAction.compute(() -> HclTypeModelKt.getContainingFile(elementAtCaret));
    assertNotNull(containingFile, "Containing file for the existing valid file should not be null");
    assertEquals("main.tf", containingFile.getName(), "Containing file should be detected properly");
  }

  @Test
  public void testDetectLightVirtualFile(CodeInsightTestFixture fixture) {
    // a light file of Consulo gets no file type by its name: the type is given
    LightVirtualFile virtualFile = new LightVirtualFile("main.tf", TerraformFileType.INSTANCE, """
      resource "example" "example" {
        for_each = {
        for index, vm in local.virtual_machines :
        vm.name => vm
        }
        name       = each.value.name
        ip_address = each.value.ip_address
      }
      """);
    PsiFile containingFile = ReadAction.compute(() -> {
      PsiFile psiFile = PsiManager.getInstance(fixture.getProject()).findFile(virtualFile);
      assertNotNull(psiFile, "We should be able to create PSI for a light virtual file");
      PsiElement element = psiFile.getFirstChild().getFirstChild();
      assertNotNull(element, () -> psiFile + " " + psiFile.getFileType() + " " + psiFile.getFirstChild());
      return HclTypeModelKt.getContainingFile(element);
    });
    assertNotNull(containingFile, "Containing file for the existing valid light virtual file should not be null");
    assertEquals("main.tf", containingFile.getName(), "We should be able to detect containing file for an Light Virtual File");
  }

  @Test
  public void testDetectWithInvalidFile(CodeInsightTestFixture fixture) throws Exception {
    PsiFile psiFile = fixture.configureByText("main.tf", """
      resource "example" "example" {
        for_each = {
        for index, vm in local.virtual_machines :
        vm.name => vm
        }
        name       = each.value.name
        ip_<caret>address = each.value.ip_address
      }
      """);
    PsiElement psiElement = TfItTestUtil.getElementAtCaret(fixture);
    //Let's invalidate the PSI file
    fixture.getProject().getUIAccess().giveAndWait(() -> FileContentUtilCore.reparseFiles(psiFile.getVirtualFile()));
    PsiFile containingFile = ReadAction.compute(() -> HclTypeModelKt.getContainingFile(psiElement));
    assertNull(containingFile, "Should not detect containing file for an invalid PSI element");
  }
}
