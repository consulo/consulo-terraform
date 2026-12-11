// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import consulo.application.ReadAction;
import consulo.document.util.TextRange;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileFactory;
import consulo.language.psi.search.IndexPattern;
import consulo.language.psi.search.IndexPatternOccurrence;
import consulo.language.psi.search.IndexPatternProvider;
import consulo.language.psi.search.IndexPatternSearch;
import consulo.language.psi.search.LightIndexPatternSearch;
import org.intellij.terraform.hcl.HclFileType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The TODO search of consulo-it is a stub (the TODO module is not headless): the occurrences of the default TODO
 * pattern are searched with the light index pattern search, multi-line (the default of the TODO configuration), as the
 * search helper does.
 */
@ExtendWith(HeadlessProjectExtension.class)
public class HCLTodoTest {
  private static final IndexPatternProvider TODO_PATTERNS = () -> new IndexPattern[]{new IndexPattern("\\btodo\\b.*", false)};

  @Test
  public void testDetectedInSingleLineComments(CodeInsightTestFixture fixture) {
    List<IndexPatternOccurrence> items = findTodoItemsLight(fixture, """

      // todo: single line

      # todo: single line

      // todo: first part
      #        second part
      """);
    assertEquals(3, items.size());
    assertTrue(items.get(0).getAdditionalTextRanges().isEmpty());
    assertTrue(items.get(1).getAdditionalTextRanges().isEmpty());
    assertFalse(items.get(2).getAdditionalTextRanges().isEmpty());
  }

  @Test
  public void testDetectedInMultiLineComments(CodeInsightTestFixture fixture) {
    List<IndexPatternOccurrence> items = findTodoItemsLight(fixture, """

      /* todo: single line */

      /*
      todo: single line
      */

      /* todo: first part
              second part*/
      """);
    assertEquals(3, items.size());
    assertTrue(items.get(0).getAdditionalTextRanges().isEmpty());
    assertTrue(items.get(1).getAdditionalTextRanges().isEmpty());
    assertFalse(items.get(2).getAdditionalTextRanges().isEmpty());
  }

  private static List<IndexPatternOccurrence> findTodoItemsLight(CodeInsightTestFixture fixture, String text) {
    return ReadAction.compute(() -> {
      PsiFile file = PsiFileFactory.getInstance(fixture.getProject()).createFileFromText("a.hcl", HclFileType.INSTANCE, text);
      List<IndexPatternOccurrence> items = new ArrayList<>(
        LightIndexPatternSearch.SEARCH.createQuery(new IndexPatternSearch.SearchParameters(file, TODO_PATTERNS, true)).findAll());
      items.sort(Comparator.comparingInt(o -> o.getTextRange().getStartOffset()));
      return items;
    });
  }
}
