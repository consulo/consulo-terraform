package com.intellij.terraform.template;

import consulo.application.ReadAction;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import com.intellij.terraform.template.editor.TftplVariableGoToDeclarationHandler;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hil.psi.ForVariable;
import org.intellij.terraform.it.hil.HilItTestUtil;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * consulo-it has no editor: the go to declaration target is looked up with {@link HilItTestUtil#findGotoDeclarationTarget}
 * (the declaration handlers, then the reference at the caret). The light fixture adds files to its source root: here they
 * go to {@link CodeInsightTestFixture#SOURCE_ROOT}, next to the configured file.
 */
@ExtendWith(HeadlessProjectExtension.class)
public class TftplGoToDeclarationTest {
  private static final String dollar = "$";
  private static final String MAIN_TF = CodeInsightTestFixture.SOURCE_ROOT + "/main.tf";

  @Test
  public void testGtdForLocalVariable(CodeInsightTestFixture fixture) throws Exception {
    PsiFile templateFile = fixture.configureByText("test.tftpl", """
      %{~ for var_1 in vars ~}
        %{~ for var_2 in var_1 ~}
           %{ if var_2 }
              $dollar{var<caret>_2}
           %{ endif }
        %{~ endfor ~}
      %{~ endfor ~}""".replace("$dollar", dollar));
    PsiElement expectedTarget = findElementWithText(templateFile, ForVariable.class, "var_2");
    PsiElement actualTarget = HilItTestUtil.findGotoDeclarationTarget(fixture);
    assertEquals(expectedTarget, actualTarget);
  }

  @Test
  @Disabled("the variables passed to templatefile() are found with ReferencesSearch: consulo-it has no Queries/PsiSearchHelper "
            + "(consulo.ide.impl)")
  public void testGtdForVariablesPassedToTemplateFunctionDirectly(CodeInsightTestFixture fixture) throws Exception {
    PsiFile terraformFile = fixture.addFileToProject(MAIN_TF, """
      resource "resource" "example" {
        content  = templatefile("test.tftpl", {variable = 123})
      }""");
    fixture.configureByText("test.tftpl", """
      %{ if vari<caret>able }
      %{ endif }""");
    PsiElement expectedTarget = findElementWithText(terraformFile, HCLProperty.class, "variable");
    PsiElement actualTarget = HilItTestUtil.findGotoDeclarationTarget(fixture);
    assertEquals(expectedTarget, actualTarget);
  }

  @Test
  @Disabled("the variables passed to templatefile() are found with ReferencesSearch: consulo-it has no Queries/PsiSearchHelper "
            + "(consulo.ide.impl)")
  public void testGtdForVariablesInsideDataLanguageSegment(CodeInsightTestFixture fixture) throws Exception {
    PsiFile terraformFile = fixture.addFileToProject(MAIN_TF, """
      resource "resource" "example" {
        content  = templatefile("test.tftpl", {variable = 123})
      }""");
    fixture.configureByText("test.tftpl", """
      $dollar{ vari<caret>able }""".replace("$dollar", dollar));
    PsiElement expectedTarget = findElementWithText(terraformFile, HCLProperty.class, "variable");
    PsiElement actualTarget = HilItTestUtil.findGotoDeclarationTarget(fixture);
    assertEquals(expectedTarget, actualTarget);
  }

  @Test
  @Disabled("ignored in the original test suite")
  public void testGtdForVariablesInsideInjectedHILLanguageSegment(CodeInsightTestFixture fixture) throws Exception {
    PsiFile terraformFile = fixture.addFileToProject(MAIN_TF, """
      resource "resource" "example" {
        content  = templatefile("test.tftpl", {variable = 123})
      }""");
    PsiFile templateFile = fixture.configureByText("test.tftpl", """
      id = "prefix$dollar{ vari<caret>able }suffix\"""".replace("$dollar", dollar));

    PsiElement injectedVariable = findElementWithText(templateFile, PsiElement.class, "variable", true, "variable".length() / 2);
    PsiElement expectedTarget = findElementWithText(terraformFile, HCLProperty.class, "variable");

    PsiElement[] targets = ReadAction.compute(() -> new TftplVariableGoToDeclarationHandler().getGotoDeclarationTargets(injectedVariable, -1, null));
    assertTrue(targets.length > 1);
    PsiElement actualTarget = targets[0];
    assertEquals(expectedTarget, actualTarget);
  }

  @Test
  @Disabled("the variables passed to templatefile() are found with ReferencesSearch: consulo-it has no Queries/PsiSearchHelper "
            + "(consulo.ide.impl)")
  public void testGtdForVariablesPassedToTemplateFunctionViaReference(CodeInsightTestFixture fixture) throws Exception {
    PsiFile terraformFile = fixture.addFileToProject(MAIN_TF, """
      resource "resource" "example" {
        content = templatefile("test.tftpl", var.fromReference)
      }

      variable "fromReference" {
        default = {
          variable = 123
        }
      }""");
    fixture.configureByText("test.tftpl", """
      %{ if vari<caret>able }
      %{ endif }""");
    PsiElement expectedTarget = findElementWithText(terraformFile, HCLProperty.class, "variable = 123", false, 3);
    PsiElement actualTarget = HilItTestUtil.findGotoDeclarationTarget(fixture);
    assertEquals(expectedTarget, actualTarget);
  }

  private static <T extends PsiElement> T findElementWithText(PsiFile file, Class<T> type, String searchedText) {
    return findElementWithText(file, type, searchedText, false, searchedText.length() / 2);
  }

  private static <T extends PsiElement> T findElementWithText(PsiFile file, Class<T> type, String searchedText, boolean injected, int shift) {
    return ReadAction.compute(() -> {
      PsiElement foundElement;
      int effectiveOffset;
      if (injected) {
        int injectedPosition = file.getText().indexOf(searchedText);
        if (injectedPosition == -1) throw new AssertionError("text '" + searchedText + "' was not found it " + file.getName());
        effectiveOffset = injectedPosition + shift;
        foundElement = file.findElementAt(effectiveOffset);
      }
      else {
        InjectedLanguageManager manager = InjectedLanguageManager.getInstance(file.getProject());
        PsiFile topLevelFile = manager.getTopLevelFile(file);
        int pos = topLevelFile.getText().indexOf(searchedText);
        if (pos == -1) throw new AssertionError("text '" + searchedText + "' was not found it " + topLevelFile.getName());
        effectiveOffset = pos + shift;
        foundElement = manager.getTopLevelFile(topLevelFile).findElementAt(effectiveOffset);
      }

      assertNotNull(foundElement, "No element was found at offset " + effectiveOffset);
      T parentOfExpectedType = PsiTreeUtil.getParentOfType(foundElement, type, true);
      assertNotNull(parentOfExpectedType, "No parent of type " + type.getSimpleName() + " was found at offset " + effectiveOffset);
      return parentOfExpectedType;
    });
  }
}
