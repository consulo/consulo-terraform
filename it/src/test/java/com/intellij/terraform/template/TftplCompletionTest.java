package com.intellij.terraform.template;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled("consulo-it has no completion: CompletionService and the lookup live in consulo.ide.impl (not headless)")
public class TftplCompletionTest {
  @Test
  public void testLoopVariableCompletion() {
  }

  @Test
  public void testNestedLoopVariableCompletion() {
  }

  @Test
  public void testNoUnrelatedCompletionAvailable() {
  }

  @Test
  public void testCompletionAvailableInDataLanguageSegment() {
  }

  @Test
  public void testCompletionAvailableInDataLanguageSegmentAndWithNoRespectToPrefix() {
  }

  @Test
  public void testCompletionAvailableInInjectedHILInsideADataLanguageSegment() {
  }

  @Test
  public void testRelevantCompletionForLoopCollection() {
  }

  @Test
  public void testExternalVariablesCompletionDirectlyFromFunctionParameter() {
  }

  @Test
  public void testExternalVariablesCompletionFromReferenceInFunctionParameter() {
  }

  @Test
  public void testExternalVariablesCompletionFromSeveralTemplateFunctionCalls() {
  }

  @Test
  public void testControlStructuresCompletionInsideTemplateBlock() {
  }
}
