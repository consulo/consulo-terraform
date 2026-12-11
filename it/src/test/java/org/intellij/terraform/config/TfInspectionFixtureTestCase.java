// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import consulo.application.ReadAction;
import consulo.application.progress.EmptyProgressIndicator;
import consulo.document.Document;
import consulo.it.CodeInsightTestFixture;
import consulo.language.editor.impl.inspection.InspectionEngine;
import consulo.language.editor.inspection.InspectionTool;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.inspection.ProblemDescriptorUtil;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.QuickFix;
import consulo.language.editor.inspection.scheme.InspectionToolWrapper;
import consulo.language.editor.inspection.scheme.LocalInspectionToolWrapper;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import consulo.undoRedo.CommandProcessor;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.it.TfItTestUtil;
import org.jspecify.annotations.Nullable;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.CharArrayReader;
import java.io.IOException;
import java.io.StreamTokenizer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Runs a local inspection in batch mode (not on the fly) over the files of {@code <testDir>/src}, compares the
 * problems with {@code <testDir>/expected.xml} (file, line, description) and checks the quick fixes against the
 * {@code after_<problem>_<fix>} files.
 * <p>
 * There is no global inspection context headless: the inspection is run file by file with the inspection engine. The
 * quick fix of an {@code after_*} file is found by the position (line and text) and the name in its header instead of
 * the indices; the file is restored after each fix by setting its text back (no undo headless). No intention preview.
 */
public abstract class TfInspectionFixtureTestCase {
  private static final Pattern POSITION = Pattern.compile("# position: (\\d+): \"(.*)\"");
  private static final Pattern FIX = Pattern.compile("# fix: \"(.*)\"");
  private static final long ASYNC_FIX_TIMEOUT_MS = 10_000;

  protected abstract String getBasePath();

  /**
   * Quick fixes that are not applied (navigation, running a tool, UI).
   */
  private static Set<String> skipQuickFixNames() {
    return Set.of(
      HCLLocalize.navigateToDuplicateQuickFixName().get(),
      HCLLocalize.showAllDuplicatesQuickFixName().get(),
      HCLLocalize.actionTfinitrequiredactionText().get(),
      HCLLocalize.disableDeepVariableSearch().get(),
      HCLLocalize.actionAddprovideractionText().get()
    );
  }

  protected void doTest(CodeInsightTestFixture fixture, String testDir, Class<? extends InspectionTool> toolClass) throws Exception {
    TfItTestUtil.enableInspections(fixture, toolClass);
    String dataDir = getBasePath() + testDir;
    Map<String, String> files = TfItTestUtil.copyDirectoryToProject(fixture, dataDir + "/src", "src");
    LocalInspectionToolWrapper toolWrapper = (LocalInspectionToolWrapper)fixture.getInspectionToolWrapper(toolClass);

    List<Problem> actual = new ArrayList<>();
    for (String path : files.keySet()) {
      PsiFile file = TfItTestUtil.findFile(fixture, path);
      for (ProblemDescriptor descriptor : runInspection(file, toolWrapper)) {
        // the line number of a problem descriptor is 1-based
        actual.add(ReadAction.compute(() -> new Problem(file.getName(), descriptor.getLineNumber(), description(descriptor))));
      }
    }
    compareProblems(loadExpected(dataDir + "/expected.xml"), actual);

    checkQuickFixes(fixture, toolWrapper, dataDir);
  }

  private static String description(ProblemDescriptor descriptor) {
    PsiElement element = descriptor.getPsiElement();
    return ProblemDescriptorUtil.renderDescriptionMessage(descriptor, element).get();
  }

  public static List<ProblemDescriptor> runInspection(PsiFile file, InspectionToolWrapper toolWrapper) {
    return ReadAction.compute(() -> {
      List<ProblemDescriptor> result = new ArrayList<>();
      Map<LocalInspectionToolWrapper, List<ProblemDescriptor>> map =
        InspectionEngine.inspectEx(List.of((LocalInspectionToolWrapper)toolWrapper), file, file.getTextRange(), file.getTextRange(),
                                   false, true, true, new EmptyProgressIndicator(), (wrapper, descriptor) -> true);
      for (ProblemDescriptor descriptor : map.values().stream().flatMap(List::stream).toList()) {
        // the batch mode reports no information level problems
        if (descriptor.getHighlightType() != ProblemHighlightType.INFORMATION) {
          result.add(descriptor);
        }
      }
      result.sort((a, b) -> Integer.compare(startOffset(a), startOffset(b)));
      return result;
    });
  }

  private static int startOffset(ProblemDescriptor descriptor) {
    PsiElement element = descriptor.getStartElement();
    return element == null ? -1 : element.getTextRange().getStartOffset();
  }

  record Problem(String file, int line, String description) {
    @Override
    public String toString() {
      return file + ":" + line + ": " + description;
    }
  }

  private static List<Problem> loadExpected(String resourcePath) throws Exception {
    String xml = TfItTestUtil.loadText(resourcePath);
    org.w3c.dom.Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
      .parse(new java.io.ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    NodeList problems = document.getElementsByTagName("problem");
    List<Problem> result = new ArrayList<>();
    for (int i = 0; i < problems.getLength(); i++) {
      Element problem = (Element)problems.item(i);
      result.add(new Problem(childText(problem, "file"), Integer.parseInt(childText(problem, "line")), childText(problem, "description")));
    }
    return result;
  }

  private static String childText(Element element, String name) {
    NodeList children = element.getElementsByTagName(name);
    return children.getLength() == 0 ? "" : children.item(0).getTextContent();
  }

  private static void compareProblems(List<Problem> expected, List<Problem> actual) {
    List<Problem> unmatchedActual = new ArrayList<>(actual);
    List<Problem> unmatchedExpected = new ArrayList<>();
    for (Problem problem : expected) {
      Problem match = null;
      for (Problem candidate : unmatchedActual) {
        if (candidate.file().equals(problem.file()) && candidate.line() == problem.line()
            && compareDescriptions(candidate.description(), problem.description())) {
          match = candidate;
          break;
        }
      }
      if (match == null) {
        unmatchedExpected.add(problem);
      }
      else {
        unmatchedActual.remove(match);
      }
    }
    if (!unmatchedExpected.isEmpty() || !unmatchedActual.isEmpty()) {
      fail("problems do not match\n  expected but not reported:\n    " + join(unmatchedExpected) +
           "\n  reported but not expected:\n    " + join(unmatchedActual) +
           "\n  all reported:\n    " + join(actual));
    }
  }

  /**
   * The words of the expected description must be in the reported one, in order.
   */
  private static boolean compareDescriptions(String reportedDescription, String expectedDescription) {
    if (expectedDescription.equals(reportedDescription)) {
      return true;
    }
    try {
      StreamTokenizer tokenizer = new StreamTokenizer(new CharArrayReader(expectedDescription.toCharArray()));
      tokenizer.quoteChar('\'');
      tokenizer.ordinaryChar('/');

      int idx = 0;
      while (tokenizer.nextToken() != StreamTokenizer.TT_EOF) {
        String word;
        if (tokenizer.sval != null) {
          word = tokenizer.sval;
        }
        else if (tokenizer.ttype == StreamTokenizer.TT_NUMBER) {
          word = Double.toString(tokenizer.nval);
        }
        else {
          continue;
        }

        idx = reportedDescription.indexOf(word, idx);
        if (idx == -1) {
          return false;
        }
        idx += word.length();
      }
      return true;
    }
    catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  private static String join(List<Problem> problems) {
    return String.join("\n    ", problems.stream().map(Problem::toString).toList());
  }

  private void checkQuickFixes(CodeInsightTestFixture fixture, LocalInspectionToolWrapper toolWrapper, String dataDir) throws Exception {
    Path root = TfItTestUtil.resourceDirectory(dataDir);
    List<Path> afterFiles;
    try (Stream<Path> stream = Files.list(root)) {
      List<Path> dirs = stream.filter(p -> p.getFileName().toString().startsWith("after_")).sorted().toList();
      afterFiles = new ArrayList<>();
      for (Path dir : dirs) {
        try (Stream<Path> children = Files.list(dir)) {
          afterFiles.addAll(children.filter(Files::isRegularFile).sorted().toList());
        }
      }
    }
    Project project = fixture.getProject();
    for (Path afterFile : afterFiles) {
      String after = Files.readString(afterFile, StandardCharsets.UTF_8).replace("\r\n", "\n");
      String[] lines = after.split("\n", 5);
      Matcher fixMatcher = FIX.matcher(lines[1]);
      Matcher positionMatcher = POSITION.matcher(lines[2]);
      assertTrue(fixMatcher.matches() && positionMatcher.matches(), "header of " + afterFile);
      String fixName = fixMatcher.group(1);
      int line = Integer.parseInt(positionMatcher.group(1));
      String elementText = positionMatcher.group(2);
      String expectedText = lines.length > 4 ? lines[4] : "";
      String what = root.relativize(afterFile) + " (fix '" + fixName + "' at " + line + ")";

      PsiFile file = TfItTestUtil.findFile(fixture, "src/" + afterFile.getFileName());
      Document document = ReadAction.compute(() -> PsiDocumentManager.getInstance(project).getDocument(file));
      String origText = ReadAction.compute(document::getText);

      ProblemDescriptor descriptor = null;
      LocalQuickFix fix = null;
      List<String> available = new ArrayList<>();
      for (ProblemDescriptor candidate : runInspection(file, toolWrapper)) {
        if (!ReadAction.compute(() -> candidate.getLineNumber() - 1 == line && firstLine(candidate.getPsiElement()).equals(elementText))) {
          continue;
        }
        QuickFix[] fixes = candidate.getFixes();
        available.add(describeFixes(fixes));
        for (QuickFix candidateFix : fixes == null ? new QuickFix[0] : fixes) {
          if (candidateFix instanceof LocalQuickFix localQuickFix && fixName.equals(candidateFix.getName().get())) {
            descriptor = candidate;
            fix = localQuickFix;
            break;
          }
        }
        if (fix != null) {
          break;
        }
      }
      if (fix == null) {
        fail(what + ": no such quick fix at the position, available: " + available);
      }
      if (skipQuickFix(fix)) {
        continue;
      }
      LocalQuickFix theFix = fix;
      ProblemDescriptor theDescriptor = descriptor;
      try {
        project.getUIAccess().giveAndWait(() -> {
          CommandProcessor.getInstance().newCommand().project(project).run(() -> {
            if (theFix.startInWriteAction()) {
              consulo.application.WriteAction.run(() -> theFix.applyFix(project, theDescriptor));
            }
            else {
              theFix.applyFix(project, theDescriptor);
            }
          });
          PsiDocumentManager.getInstance(project).commitAllDocuments();
        });
      }
      catch (RuntimeException e) {
        String missing = missingService(e);
        if (missing == null) {
          throw e;
        }
        // a service of the IDE the fix needs (FileModificationService, RefactoringFactory...) is not headless
        System.err.println("SKIPPED quick fix check " + what + ": " + missing);
        TfItTestUtil.runWriteCommand(project, () -> document.setText(origText));
        continue;
      }
      String newText = ReadAction.compute(document::getText);
      if (newText.equals(origText) && !expectedText.stripTrailing().equals(origText.stripTrailing())) {
        newText = waitForAsyncChange(project, document, origText);
      }
      if (!expectedText.stripTrailing().equals(newText.stripTrailing())) {
        // no formatter headless (CodeStyleInternalHelper): the white space around the changed PSI is not adjusted
        assertEquals(expectedText.replaceAll("\\s+", ""), newText.replaceAll("\\s+", ""), "quickfix result " + what);
        System.err.println("quick fix check " + what + ": the result differs in white space only");
      }

      if (!newText.equals(origText)) {
        TfItTestUtil.runWriteCommand(project, () -> document.setText(origText));
      }
    }
  }

  /**
   * Fixes that run a refactoring (RefactoringFactory.createRename(...).run()) search usages in the background and change
   * the document later on the UI thread.
   */
  private static String waitForAsyncChange(Project project, Document document, String origText) throws InterruptedException {
    long deadline = System.currentTimeMillis() + ASYNC_FIX_TIMEOUT_MS;
    while (System.currentTimeMillis() < deadline) {
      project.getUIAccess().giveAndWait(() -> PsiDocumentManager.getInstance(project).commitAllDocuments());
      String text = ReadAction.compute(document::getText);
      if (!text.equals(origText)) {
        return text;
      }
      Thread.sleep(50);
    }
    return ReadAction.compute(document::getText);
  }

  private static @Nullable String missingService(Throwable e) {
    for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
      if (t.getMessage() != null && t.getMessage().contains("is not bind")) {
        return t.getMessage();
      }
      if (t instanceof StackOverflowError) {
        // the formatter asks for the current command name: HeadlessCommandProcessor has no getCurrentCommandName
        for (StackTraceElement element : t.getStackTrace()) {
          if (element.getMethodName().equals("getCurrentCommandName")) {
            return "StackOverflowError in CommandProcessor.getCurrentCommandName (not implemented headless)";
          }
        }
      }
    }
    return null;
  }

  private static String describeFixes(QuickFix @Nullable [] fixes) {
    List<String> names = new ArrayList<>();
    for (QuickFix fix : fixes == null ? new QuickFix[0] : fixes) {
      names.add(fix.getName().get());
    }
    return names.toString();
  }

  private static String firstLine(@Nullable PsiElement element) {
    if (element == null) {
      return "";
    }
    String text = element.getText();
    int newLine = text.indexOf('\n');
    return newLine < 0 ? text : text.substring(0, newLine);
  }

  protected boolean skipQuickFix(LocalQuickFix fix) {
    String name = fix.getName().get();
    return skipQuickFixNames().contains(name) || name.matches("^Save '[a-zA-Z]*' to dictionary$");
  }
}
