/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.terraform.template;

import consulo.project.Project;
import consulo.test.junit.impl.extension.ConsuloProjectLoader;
import org.intellij.terraform.ParsingTestFixture;
import org.intellij.terraform.hil.psi.template.TftplLanguage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ConsuloProjectLoader.class)
public class TftplParserTest {
  private ParsingTestFixture parsing;

  @BeforeEach
  public void setUp(Project project, TestInfo testInfo) {
    parsing = new ParsingTestFixture(project, testInfo, "template/parser", "tftpl", false, TftplLanguage.INSTANCE);
    parsing.setCheckAllPsiRoots(false);
  }

  private void doRunTest() {
    doRunTest(false, true);
  }

  private void doRunTest(boolean skipSpaces, boolean ensureNoErrorElements) {
    boolean prevValue = parsing.getSkipSpaces();
    parsing.setSkipSpaces(skipSpaces);
    parsing.doTest(true, ensureNoErrorElements);
    parsing.setSkipSpaces(prevValue);
  }

  @Test
  public void testCorrectForLoop() {
    doRunTest();
  }

  @Test
  public void testNestedConstructions() {
    doRunTest();
  }

  @Test
  public void testIfExpression() {
    doRunTest();
  }

  @Test
  public void testForLoop() {
    doRunTest();
  }

  @Test
  public void testCorrectBracesInDataLanguage() {
    doRunTest();
  }

  @Test
  public void testExampleWithDataLanguage() {
    doRunTest();
  }

  @Test
  public void testSimpleExamples() {
    doRunTest();
  }

  @Test
  public void testForIncomplete() {
    doRunTest(false, false);
  }

  @Test
  public void testIfIncomplete() {
    doRunTest(false, false);
  }

  @Test
  public void testForLoopWithError() {
    doRunTest(false, false);
  }

  @Test
  public void testIncorrectBracesInDataLanguage() {
    doRunTest(false, false);
  }

  @Test
  public void testIncorrectOpeningBraceInIlSegment() {
    doRunTest(false, false);
  }
}
