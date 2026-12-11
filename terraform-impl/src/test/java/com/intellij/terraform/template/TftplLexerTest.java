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

import com.intellij.terraform.template.lexer.TerraformTemplateLexer;
import org.intellij.terraform.LexerTestFixture;
import org.junit.jupiter.api.Test;

public class TftplLexerTest {
  private final LexerTestFixture lexer = new LexerTestFixture(() -> new TerraformTemplateLexer());

  private void doTest(String text, String expected) {
    lexer.doTest(text, expected);
  }

  @Test
  public void testBrokenFor() {
    doTest(
      "%{~ for a in b ~}\n\n%{~~~ endfor }\n",
      "TEMPLATE_START ('%{~')\nWHITE_SPACE (' ')\nfor ('for')\nWHITE_SPACE (' ')\nID ('a')\nWHITE_SPACE (' ')\nin ('in')\nWHITE_SPACE (' ')\nID ('b')\nWHITE_SPACE (' ')\n} ('~}')\nDATA_LANGUAGE_TOKEN_UNPARSED ('\\n\\n')\nTEMPLATE_START ('%{~')\n~ ('~')\n~ ('~')\nWHITE_SPACE (' ')\nendfor ('endfor')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED ('\\n') ");
  }

  @Test
  public void testInvalidCharactersBeforeForLoopPin() {
    doTest("%{ %{ for a in }\n%{endfor}",
           "TEMPLATE_START ('%{')\nWHITE_SPACE (' ')\n% ('%')\nBAD_CHARACTER ('{')\nWHITE_SPACE (' ')\nfor ('for')\nWHITE_SPACE (' ')\nID ('a')\nWHITE_SPACE (' ')\nin ('in')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED ('\\n')\nTEMPLATE_START ('%{')\nendfor ('endfor')\n} ('}')");
  }

  @Test
  public void testForLoop() {
    doTest("%{ for a in }\n  123\n%{endfor~}",
    "TEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nfor ('for')\nWHITE_SPACE (' ')\nID ('a')\nWHITE_SPACE (' ')\nin ('in')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED ('\\n  123\\n')\nTEMPLATE_START ('%{')\nendfor ('endfor')\n} ('~}')");
  }

  @Test
  public void testString() {
    doTest(
      "\"${hi}\"",
      "DATA_LANGUAGE_TOKEN_UNPARSED ('\"${hi}\"')");
  }

  @Test
  public void testDollarTemplateSegment() {
    doTest("%{ if variable > 3 }\nfoo\n${variable}\nbar\n%{ endif }", "TEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nif ('if')\nWHITE_SPACE (' ')\nID ('variable')\nWHITE_SPACE (' ')\n> ('>')\nWHITE_SPACE (' ')\nNUMBER ('3')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED ('\\nfoo\\n')\n${ ('${')\nID ('variable')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED ('\\nbar\\n')\nTEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nendif ('endif')\nWHITE_SPACE (' ')\n} ('}')");
  }

  @Test
  public void testDetectProhibitedInterpolationInsideTemplateSegment() {
    doTest("%{ if ${a} }", "TEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nif ('if')\nWHITE_SPACE (' ')\nBAD_CHARACTER ('$')\nBAD_CHARACTER ('{')\nID ('a')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED (' }')");
  }

  @Test
  public void testRealLife() {
    doTest("{\n  %{ if a > 4 ||  b == true && method(a, d) }\n  \"example_property\": 123,\n  %{ endif }\n  %{if jade_v != \"\" }\n  \"jade\": ${jade_v},\n  %{ endif }\n}",
           "DATA_LANGUAGE_TOKEN_UNPARSED ('{\\n  ')\nTEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nif ('if')\nWHITE_SPACE (' ')\nID ('a')\nWHITE_SPACE (' ')\n> ('>')\nWHITE_SPACE (' ')\nNUMBER ('4')\nWHITE_SPACE (' ')\n|| ('||')\nWHITE_SPACE ('  ')\nID ('b')\nWHITE_SPACE (' ')\n== ('==')\nWHITE_SPACE (' ')\ntrue ('true')\nWHITE_SPACE (' ')\n&& ('&&')\nWHITE_SPACE (' ')\nID ('method')\n( ('(')\nID ('a')\n, (',')\nWHITE_SPACE (' ')\nID ('d')\n) (')')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED ('\\n  \"example_property\": 123,\\n  ')\nTEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nendif ('endif')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED ('\\n  ')\nTEMPLATE_START ('%{')\nif ('if')\nWHITE_SPACE (' ')\nID ('jade_v')\nWHITE_SPACE (' ')\n!= ('!=')\nWHITE_SPACE (' ')\nDOUBLE_QUOTED_STRING ('\"\"')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED ('\\n  \"jade\": ')\n${ ('${')\nID ('jade_v')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED (',\\n  ')\nTEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nendif ('endif')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED ('\\n}')");
  }

  @Test
  public void testSkeleton() {
    doTest("%{} abc", "TEMPLATE_START ('%{')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED (' abc')");
  }

  @Test
  public void testIfCondition() {
    doTest("%{ if method(a, b) } { true } %{ else } { false }",
           "TEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nif ('if')\nWHITE_SPACE (' ')\nID ('method')\n( ('(')\nID ('a')\n, (',')\nWHITE_SPACE (' ')\nID ('b')\n) (')')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED (' { true } ')\nTEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nelse ('else')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED (' { false }')");
  }

  @Test
  public void testJsonTemplate() {
    doTest(
      "%{if variable != \"\" }\n",
      "TEMPLATE_START ('%{')\nif ('if')\nWHITE_SPACE (' ')\nID ('variable')\nWHITE_SPACE (' ')\n!= ('!=')\nWHITE_SPACE (' ')\nDOUBLE_QUOTED_STRING ('\"\"')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED ('\\n')"
    );
  }

  @Test
  public void testOpeningBraceInIlSegment() {
    doTest("%{ if {true} }",
           "TEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nif ('if')\nWHITE_SPACE (' ')\nBAD_CHARACTER ('{')\ntrue ('true')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED (' }')");
  }

  @Test
  public void testIncorrectBracesInDataLanguage() {
    doTest("%{ if true } }}}} %{ else } }}{{{}",
           "TEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nif ('if')\nWHITE_SPACE (' ')\ntrue ('true')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED (' }}}} ')\nTEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nelse ('else')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED (' }}{{{}')");
  }

  @Test
  public void testCorrectBracesInDataLanguage() {
    doTest("%{ if true } { yes } %{ else } { no }",
           "TEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nif ('if')\nWHITE_SPACE (' ')\ntrue ('true')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED (' { yes } ')\nTEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nelse ('else')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED (' { no }')");
  }

  @Test
  public void testExampleWithDataLanguage() {
    doTest("hello %{ if a.b.c } 1.3 world %{ else } intellij  2.2 %{ endif } rulezzz",
           "DATA_LANGUAGE_TOKEN_UNPARSED ('hello ')\nTEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nif ('if')\nWHITE_SPACE (' ')\nID ('a')\n. ('.')\nID ('b')\n. ('.')\nID ('c')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED (' 1.3 world ')\nTEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nelse ('else')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED (' intellij  2.2 ')\nTEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nendif ('endif')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED (' rulezzz')"
    );
  }

  @Test
  public void testSimpleExamples() {
    doTest("%{ if a.b.c } 1.3 %{ else } 2.2 %{ endif }",
           "TEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nif ('if')\nWHITE_SPACE (' ')\nID ('a')\n. ('.')\nID ('b')\n. ('.')\nID ('c')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED (' 1.3 ')\nTEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nelse ('else')\nWHITE_SPACE (' ')\n} ('}')\nDATA_LANGUAGE_TOKEN_UNPARSED (' 2.2 ')\nTEMPLATE_START ('%{')\nWHITE_SPACE (' ')\nendif ('endif')\nWHITE_SPACE (' ')\n} ('}')"
    );
  }
}
