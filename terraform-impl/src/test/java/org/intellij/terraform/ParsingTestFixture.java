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
package org.intellij.terraform;

import consulo.language.Language;
import consulo.language.file.FileViewProvider;
import consulo.language.impl.DebugUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiErrorElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileFactory;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.TestInfo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Parser test helpers: loads {@code <testName>.<fileExt>} from the test resources directory, parses it with the language
 * and compares the PSI tree with {@code <testName>.txt}.
 * <p>
 * On a mismatch the actual tree is written to {@code <build dir>/parser-actual/<data dir>/<name>.txt}.
 */
public final class ParsingTestFixture {
  private final Project myProject;
  private final String myDataDir;
  private final Language myLanguage;
  private String myTestName;
  private String myFileExt;
  private boolean mySkipSpaces;
  private boolean myIncludeRanges;
  private boolean myCheckAllPsiRoots = true;
  private @Nullable PsiFile myFile;

  /**
   * @param dataDir resources directory of the test data, without leading and trailing slashes
   */
  public ParsingTestFixture(Project project, TestInfo testInfo, String dataDir, String fileExt, boolean lowercaseFirstLetter, Language language) {
    myProject = project;
    myDataDir = dataDir;
    myFileExt = fileExt;
    myLanguage = language;
    myTestName = getTestName(testInfo.getTestMethod().orElseThrow().getName(), lowercaseFirstLetter);
  }

  public static String getTestName(String methodName, boolean lowercaseFirstLetter) {
    String name = methodName.startsWith("test") ? methodName.substring("test".length()) : methodName;
    if (lowercaseFirstLetter && !name.isEmpty() && !isAllUppercaseName(name)) {
      name = Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }
    return name;
  }

  private static boolean isAllUppercaseName(String name) {
    int uppercaseChars = 0;
    for (int i = 0; i < name.length(); i++) {
      char c = name.charAt(i);
      if (Character.isLowerCase(c)) {
        return false;
      }
      if (Character.isUpperCase(c)) {
        uppercaseChars++;
      }
    }
    return uppercaseChars >= 3;
  }

  public Project getProject() {
    return myProject;
  }

  public String getTestName() {
    return myTestName;
  }

  public void setTestName(String testName) {
    myTestName = testName;
  }

  public String getFileExt() {
    return myFileExt;
  }

  public void setFileExt(String fileExt) {
    myFileExt = fileExt;
  }

  public boolean getSkipSpaces() {
    return mySkipSpaces;
  }

  public void setSkipSpaces(boolean skipSpaces) {
    mySkipSpaces = skipSpaces;
  }

  public boolean getIncludeRanges() {
    return myIncludeRanges;
  }

  public void setIncludeRanges(boolean includeRanges) {
    myIncludeRanges = includeRanges;
  }

  public boolean getCheckAllPsiRoots() {
    return myCheckAllPsiRoots;
  }

  public void setCheckAllPsiRoots(boolean checkAllPsiRoots) {
    myCheckAllPsiRoots = checkAllPsiRoots;
  }

  public @Nullable PsiFile getFile() {
    return myFile;
  }

  public void doTest(boolean checkResult) {
    doTest(checkResult, false);
  }

  public void doTest(boolean checkResult, boolean ensureNoErrorElements) {
    String name = myTestName;
    String text = loadFile(name + "." + myFileExt);
    PsiFile file = parseFile(name, text);
    if (checkResult) {
      checkResult(name, file);
      if (ensureNoErrorElements) {
        ensureNoErrorElements(file);
      }
    }
    else {
      toParseTreeText(file, mySkipSpaces, myIncludeRanges);
    }
  }

  public void doCodeTest(String code) {
    PsiFile file = createPsiFile("a", code);
    myFile = file;
    ensureParsed(file);
    assertEquals(code, file.getText());
    checkResult(myTestName, file);
  }

  public PsiFile parseFile(String name, String text) {
    PsiFile file = createPsiFile(name, text);
    myFile = file;
    FileViewProvider viewProvider = file.getViewProvider();
    assertEquals(text, viewProvider.getContents().toString(), "virtual file text mismatch");
    assertNotNull(viewProvider.getDocument());
    assertEquals(text, viewProvider.getDocument().getText(), "doc text mismatch");
    for (PsiFile root : myCheckAllPsiRoots ? viewProvider.getAllFiles() : java.util.List.of(file)) {
      assertEquals(root.getViewProvider().getContents().toString(), root.getText(), "psi text mismatch");
      ensureParsed(root);
    }
    return file;
  }

  public PsiFile createPsiFile(String name, String text) {
    return createFile(name + "." + myFileExt, text);
  }

  public PsiFile createFile(String name, String text) {
    PsiFile file = PsiFileFactory.getInstance(myProject).createFileFromText(name, myLanguage, text);
    assertNotNull(file, "No PSI file for " + name + " and the language " + myLanguage.getID());
    return file;
  }

  public static void ensureParsed(PsiFile file) {
    file.accept(new PsiElementVisitor() {
      @Override
      public void visitElement(PsiElement element) {
        element.acceptChildren(this);
      }
    });
  }

  public static void ensureNoErrorElements(PsiFile file) {
    PsiErrorElement error = PsiTreeUtil.findChildOfType(file, PsiErrorElement.class);
    if (error != null) {
      fail("Found PsiErrorElement '" + error.getErrorDescription() + "' at " + error.getTextRange());
    }
  }

  public void checkResult(String targetDataName, PsiFile file) {
    FileViewProvider provider = file.getViewProvider();
    Set<Language> languages = provider.getLanguages();
    if (!myCheckAllPsiRoots || languages.size() == 1) {
      checkResultText(targetDataName + ".txt", toParseTreeText(file, mySkipSpaces, myIncludeRanges).trim());
      return;
    }
    for (Language language : languages) {
      PsiFile root = provider.getPsi(language);
      assertNotNull(root);
      checkResultText(targetDataName + "." + language.getID() + ".txt", toParseTreeText(root, mySkipSpaces, myIncludeRanges).trim());
    }
  }

  public void checkResultText(String expectedFileName, String actual) {
    String expected = loadExpected(expectedFileName);
    String actualText = actual.trim();
    if (expected == null || !expected.equals(actualText)) {
      writeActual(expectedFileName, actualText);
    }
    if (expected == null) {
      fail("No expected file " + myDataDir + "/" + expectedFileName + ", the actual tree is written to the build directory");
    }
    assertEquals(expected, actualText);
  }

  private void writeActual(String fileName, String text) {
    try {
      String buildDir = System.getProperty("tf.test.actual.dir", "target");
      Path dir = Path.of(buildDir, "parser-actual", myDataDir);
      Files.createDirectories(dir);
      Files.writeString(dir.resolve(fileName), text + "\n", StandardCharsets.UTF_8);
    }
    catch (IOException ignored) {
    }
  }

  public String loadFile(String name) {
    String text = loadResource(name);
    if (text == null) {
      throw new AssertionError("can't load test data file " + myDataDir + "/" + name);
    }
    return text.trim();
  }

  private @Nullable String loadExpected(String name) {
    String text = loadResource(name);
    return text == null ? null : text.trim();
  }

  private @Nullable String loadResource(String name) {
    try (InputStream stream = ParsingTestFixture.class.getResourceAsStream("/" + myDataDir + "/" + name)) {
      if (stream == null) {
        return null;
      }
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
    catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  public static String toParseTreeText(PsiElement file, boolean skipSpaces, boolean printRanges) {
    return DebugUtil.psiToString(file, skipSpaces, printRanges);
  }
}
