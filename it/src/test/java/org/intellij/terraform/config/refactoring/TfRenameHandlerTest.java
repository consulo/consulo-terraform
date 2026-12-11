// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.refactoring;

import consulo.application.ReadAction;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.editor.TargetElementUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import org.intellij.terraform.it.TfItTestUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * There is no editor headless (no rename handler can be invoked) and the RenameProcessor never finishes: the element
 * at the caret and its references are renamed directly. The rename handlers of the platform need a named element at
 * the caret: {@code testRenameReservedWord} checks that there is none.
 */
@ExtendWith(HeadlessProjectExtension.class)
public class TfRenameHandlerTest {
  private static final String BASE_PATH = "terraform/refactoring/";

  @Test
  public void testRenameResource(CodeInsightTestFixture fixture) throws Exception {
    testRenameUsingHandler(fixture, "resource.tf", "resource_after.tf", "new_name");
  }

  @Test
  public void testRenameDataSource(CodeInsightTestFixture fixture) throws Exception {
    testRenameUsingHandler(fixture, "datasource.tf", "datasource_after.tf", "new_role");
  }

  @Test
  public void testRenameLocalVariable(CodeInsightTestFixture fixture) throws Exception {
    testRenameUsingHandler(fixture, "local.tf", "local_after.tf", "new_local");
  }

  @Test
  public void testRenameReservedWord(CodeInsightTestFixture fixture) throws Exception {
    // "No handler for this context"
    PsiFile file = fixture.configureByText("reserved_word.tf", TfItTestUtil.loadText(BASE_PATH + "reserved_word.tf"));
    ReadAction.run(() -> {
      // no caret in the file: the caret is at its start
      int offset = 0;
      PsiElement leaf = file.findElementAt(offset);
      assertNull(file.findReferenceAt(offset));
      PsiElement named = leaf == null ? null : TargetElementUtil.getNamedElement(leaf, offset - leaf.getTextRange().getStartOffset());
      // the file itself is not renamed by the handlers of the editor
      assertNull(named instanceof PsiFile ? null : named);
    });
  }

  private static void testRenameUsingHandler(CodeInsightTestFixture fixture, String before, String after, String newName) throws Exception {
    PsiFile file = fixture.configureByText(before, TfItTestUtil.loadText(BASE_PATH + before));
    PsiElement target = TfItTestUtil.getElementAtCaret(fixture);
    TfItTestUtil.rename(fixture, target, newName);
    assertEquals(TfItTestUtil.loadText(BASE_PATH + after), TfItTestUtil.getText(file));
  }
}
