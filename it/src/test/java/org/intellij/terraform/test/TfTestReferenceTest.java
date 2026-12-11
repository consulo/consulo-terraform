package org.intellij.terraform.test;

import consulo.application.ReadAction;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.psi.PsiReference;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.intellij.terraform.test.TfTestConstantsKt.TF_TEST_EXTENSION;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The light fixture adds files to its source root: here they go to {@link CodeInsightTestFixture#SOURCE_ROOT}, next to
 * the configured file.
 */
@ExtendWith(HeadlessProjectExtension.class)
public class TfTestReferenceTest {
  private static final String fileName = "base." + TF_TEST_EXTENSION;

  @Test
  public void testVariablesReference(CodeInsightTestFixture fixture) throws Exception {
    fixture.addFileToProject(CodeInsightTestFixture.SOURCE_ROOT + "/variables.tf", """
      variable "region" {
        type = string
      }
      variable "instance_count" {
        type = number
      }""");

    fixture.configureByText(fileName, """
      variables {
        <caret>region = "us-east-1"
        instance_count = 3
      }""");

    PsiReference reference = fixture.getReferenceAtCaretPosition();
    ReadAction.run(() -> {
      if (!((reference != null ? reference.resolve() : null) instanceof HCLBlock variable)) {
        throw new AssertionError("Expected variable block");
      }
      assertEquals("region", variable.getName());
      assertTrue(TfPsiPatterns.VariableRootBlock.accepts(variable));
    });
  }

  @Test
  public void testVariablesReferenceBasedOnModuleSource(CodeInsightTestFixture fixture) throws Exception {
    fixture.addFileToProject(CodeInsightTestFixture.SOURCE_ROOT + "/credentials/variables.tf", """
      variable "access_key" {
        type = string
      }""");

    fixture.configureByText(fileName, """
      run "credentials" {
        module {
          source = "./credentials"
        }
        variables {
          <caret>access_key = "test"
        }
      }""");

    PsiReference reference = fixture.getReferenceAtCaretPosition();
    ReadAction.run(() -> {
      if (!((reference != null ? reference.resolve() : null) instanceof HCLBlock variable)) {
        throw new AssertionError("Expected variable block");
      }
      assertEquals("access_key", variable.getName());

      VirtualFile variableDirectory = variable.getContainingFile().getVirtualFile() != null
                                      ? variable.getContainingFile().getVirtualFile().getParent() : null;
      assertNotNull(variableDirectory);
      assertTrue(variableDirectory.isDirectory(), "Expected directory");
      assertEquals("credentials", variableDirectory.getName());

      assertTrue(TfPsiPatterns.VariableRootBlock.accepts(variable));
    });
  }
}
