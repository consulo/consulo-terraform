package com.intellij.terraform.template.codeinsight;

import consulo.application.ReadAction;
import consulo.document.util.TextRange;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiReference;
import com.intellij.terraform.template.HclFileReference;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The light fixture adds files to its source root: here they go to {@link CodeInsightTestFixture#SOURCE_ROOT}, next to
 * the configured file.
 */
@ExtendWith(HeadlessProjectExtension.class)
public class HclFileReferenceTest {
  private static final String dollar = "$";

  @Test
  public void testFileReferencePresentInTemplatefileFunction(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("main.tf", """
      resource "aws_instance" "demo_vm" {
        user_data = templatefile("abc/<caret>def", { request_id = "REQ000129834", name = "John" })
      }""");
    PsiReference fileReference = fixture.getReferenceAtCaretPosition();
    assertTrue(fileReference instanceof HclFileReference, String.valueOf(fileReference));
    assertEquals(TextRange.create(1, 8), ReadAction.compute(fileReference::getRangeInElement));
  }

  @Test
  public void testFileReferenceResolveInPlainString(CodeInsightTestFixture fixture) throws Exception {
    PsiFile expectedReferenceTarget = fixture.addFileToProject(CodeInsightTestFixture.SOURCE_ROOT + "/foo/bar/buzz.tftpl", "");
    fixture.configureByText("main.tf", """
        resource "aws_instance" "demo_vm" {
          user_data = templatefile("foo/bar/buzz<caret>.tftpl")
        }""");
    PsiReference fileReference = fixture.getReferenceAtCaretPosition();
    assertTrue(fileReference instanceof HclFileReference, String.valueOf(fileReference));
    assertEquals(expectedReferenceTarget, ReadAction.compute(fileReference::resolve));
  }

  @Test
  public void testFileReferenceResolveWorksInStringTemplate(CodeInsightTestFixture fixture) throws Exception {
    // resolve uses a pretty simple heuristic that could be improved by implementing string evaluator
    PsiFile expectedReferenceTarget = fixture.addFileToProject(CodeInsightTestFixture.SOURCE_ROOT + "/foo/bar/buzz.tftpl", "");
    fixture.configureByText("main.tf", """
        resource "aws_instance" "demo_vm" {
          user_data = templatefile("$dollar{var.example}/buzz<caret>.tftpl")
        }""".replace("$dollar", dollar));
    PsiReference fileReference = fixture.getReferenceAtCaretPosition();
    assertTrue(fileReference instanceof HclFileReference, String.valueOf(fileReference));
    assertEquals(expectedReferenceTarget, ReadAction.compute(fileReference::resolve));
  }

  @Test
  @Disabled("consulo-it has no completion: CompletionService and the lookup live in consulo.ide.impl (not headless)")
  public void testTemplateReferenceCompletion() {
  }

  @Test
  @Disabled("consulo-it has no completion: CompletionService and the lookup live in consulo.ide.impl (not headless)")
  public void testNestedFolderTemplateReferenceCompletion() {
  }

  @Test
  @Disabled("consulo-it has no completion: CompletionService and the lookup live in consulo.ide.impl (not headless)")
  public void testNestedFolderTemplateRelativePathExtractedCorrectly() {
  }
}
