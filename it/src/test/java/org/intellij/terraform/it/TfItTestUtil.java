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
package org.intellij.terraform.it;

import consulo.application.ReadAction;
import consulo.document.Document;
import consulo.document.DocumentWindow;
import consulo.document.util.TextRange;
import consulo.it.CodeInsightTestFixture;
import consulo.it.daemon.ExpectedHighlight;
import consulo.it.daemon.ExpectedHighlightingData;
import consulo.language.editor.TargetElementUtil;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.editor.annotation.HighlightSeverity;
import consulo.language.editor.inspection.InspectionTool;
import consulo.language.editor.impl.internal.inspection.scheme.InspectionProfileImpl;
import consulo.language.editor.inspection.scheme.InspectionProjectProfileManager;
import consulo.language.editor.rawHighlight.HighlightInfo;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.psi.PsiNamedElement;
import consulo.language.psi.PsiPolyVariantReference;
import consulo.language.psi.PsiReference;
import consulo.language.psi.ResolveResult;
import consulo.language.psi.search.ReferencesSearch;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeManager;
import consulo.localize.impl.IndexLocalizeLoader;
import consulo.localize.impl.LocalizeKeyText;
import consulo.project.Project;
import consulo.undoRedo.CommandProcessor;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Helpers for the HCL/Terraform integration tests: what consulo-it does not provide (localize texts, test data
 * directories, highlighting checks with warnings, rename without the RenameProcessor).
 */
public final class TfItTestUtil {
  private TfItTestUtil() {
  }

  private static final Set<HighlightSeverity> CHECKED_SEVERITIES =
    Set.of(HighlightSeverity.ERROR, HighlightSeverity.WARNING, HighlightSeverity.WEAK_WARNING,
           HighlightSeverity.GENERIC_SERVER_ERROR_OR_WARNING);

  // ---------------------------------------------------------------- resources

  public static String loadText(String resourcePath) throws IOException {
    try (InputStream stream = TfItTestUtil.class.getResourceAsStream("/" + resourcePath)) {
      Objects.requireNonNull(stream, resourcePath);
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
  }

  public static Path resourceDirectory(String resourcePath) {
    URL url = Objects.requireNonNull(TfItTestUtil.class.getResource("/" + resourcePath), resourcePath);
    try {
      return Path.of(url.toURI());
    }
    catch (URISyntaxException e) {
      throw new IllegalStateException(e);
    }
  }

  /**
   * Copies a test data directory into the project ({@code targetPath} is relative to the project root) as it is,
   * highlighting markup included (as the original test framework does); the texts are returned by their project
   * relative paths, {@link #testHighlighting} strips the markup of the file it checks.
   */
  public static Map<String, String> copyDirectoryToProject(CodeInsightTestFixture fixture, String resourcePath, String targetPath)
    throws Exception {
    Path root = resourceDirectory(resourcePath);
    Map<String, String> markedUp = new LinkedHashMap<>();
    List<Path> files;
    try (Stream<Path> stream = Files.walk(root)) {
      files = stream.filter(Files::isRegularFile).sorted().toList();
    }
    for (Path file : files) {
      String relative = root.relativize(file).toString().replace('\\', '/');
      String target = targetPath.isEmpty() || targetPath.equals(".") ? relative : targetPath + "/" + relative;
      String text = Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n");
      markedUp.put(target, text);
      fixture.addFileToProject(target, text);
    }
    return markedUp;
  }

  public static String stripMarkup(String text) {
    try {
      return ExpectedHighlightingData.parse(text).getText();
    }
    catch (RuntimeException e) {
      return text;
    }
  }

  // ---------------------------------------------------------------- localize

  private static boolean ourLocalizeInstalled;

  static {
    installLocalize();
  }

  /**
   * consulo-it loads no localize library (there are no plugins headless): every texts was the id of its key. Loads the
   * {@code en_US} libraries of the classpath into the localize manager, so descriptions are the real texts.
   */
  @SuppressWarnings("unchecked")
  public static synchronized void installLocalize() {
    if (ourLocalizeInstalled) {
      return;
    }
    ourLocalizeInstalled = true;
    try {
      LocalizeManager manager = LocalizeManager.get();
      Field localizesField = manager.getClass().getDeclaredField("myLocalizes");
      localizesField.setAccessible(true);
      Map<Locale, Map<String, Object>> localizes = (Map<Locale, Map<String, Object>>)localizesField.get(manager);
      Map<String, Object> byId = localizes.computeIfAbsent(Locale.US, l -> new ConcurrentHashMap<>());

      String directory = "LOCALIZE-LIB/en_US/";
      Enumeration<URL> roots = TfItTestUtil.class.getClassLoader().getResources(directory);
      Map<String, URL> yamlFiles = new LinkedHashMap<>();
      while (roots.hasMoreElements()) {
        URL root = roots.nextElement();
        if ("jar".equals(root.getProtocol())) {
          String path = root.getPath();
          String jarPath = path.substring("file:".length(), path.indexOf("!/"));
          try (JarFile jar = new JarFile(java.net.URLDecoder.decode(jarPath, StandardCharsets.UTF_8))) {
            for (JarEntry entry : java.util.Collections.list(jar.entries())) {
              String name = entry.getName();
              if (name.startsWith(directory) && name.endsWith(".yaml") && name.indexOf('/', directory.length()) < 0) {
                yamlFiles.putIfAbsent(name.substring(directory.length(), name.length() - ".yaml".length()),
                                      new URL("jar:file:" + jarPath + "!/" + name));
              }
            }
          }
        }
        else if ("file".equals(root.getProtocol())) {
          try (Stream<Path> stream = Files.list(Path.of(root.toURI()))) {
            for (Path file : stream.toList()) {
              String name = file.getFileName().toString();
              if (name.endsWith(".yaml")) {
                yamlFiles.putIfAbsent(name.substring(0, name.length() - ".yaml".length()), file.toUri().toURL());
              }
            }
          }
        }
      }
      for (Map.Entry<String, URL> entry : yamlFiles.entrySet()) {
        Map<String, LocalizeKeyText> texts = new HashMap<>();
        try (InputStream stream = entry.getValue().openStream()) {
          Map<String, Map<String, Object>> yaml = new Yaml().load(stream);
          if (yaml == null) {
            continue;
          }
          for (Map.Entry<String, Map<String, Object>> key : yaml.entrySet()) {
            Object text = key.getValue() == null ? null : key.getValue().get("text");
            texts.put(key.getKey().toLowerCase(Locale.ROOT), new LocalizeKeyText(text == null ? "" : String.valueOf(text)));
          }
        }
        byId.putIfAbsent(entry.getKey(), new IndexLocalizeLoader(entry.getKey(), null, texts));
      }

      Field modificationCount = manager.getClass().getDeclaredField("myModificationCount");
      modificationCount.setAccessible(true);
      modificationCount.setByte(manager, (byte)(modificationCount.getByte(manager) + 1));
    }
    catch (Exception e) {
      throw new IllegalStateException("can't install the localize libraries", e);
    }
  }

  // ---------------------------------------------------------------- inspections & highlighting

  /**
   * Leaves exactly the given inspections enabled - including the ones that are off by default.
   */
  @SafeVarargs
  public static void enableInspections(CodeInsightTestFixture fixture, Class<? extends InspectionTool>... toolClasses) {
    enableInspections(fixture, List.of(toolClasses));
  }

  public static void enableInspections(CodeInsightTestFixture fixture, Collection<Class<? extends InspectionTool>> toolClasses) {
    fixture.enableInspections(toolClasses);
    Project project = fixture.getProject();
    InspectionProfileImpl profile = (InspectionProfileImpl)InspectionProjectProfileManager.getInstance(project).getCurrentProfile();
    for (Class<? extends InspectionTool> toolClass : toolClasses) {
      String shortName = fixture.getInspectionToolWrapper(toolClass).getShortName();
      profile.enableTool(shortName, project);
    }
  }

  /**
   * Configures the file by its marked up text (descriptions in plain text) and checks errors, warnings and weak
   * warnings (no infos), as {@code checkHighlighting()} of the original tests.
   */
  public static PsiFile configureAndCheck(CodeInsightTestFixture fixture, String fileName, String markedUp) throws Exception {
    PsiFile file = fixture.configureByText(fileName, markedUp);
    checkHighlighting(fixture);
    return file;
  }

  /**
   * Configures a file already written into the project (by its marked up text) and checks its highlighting.
   */
  public static void testHighlighting(CodeInsightTestFixture fixture, String projectRelativePath, String markedUp) throws Exception {
    String prefix = CodeInsightTestFixture.SOURCE_ROOT + "/";
    if (!projectRelativePath.startsWith(prefix)) {
      throw new IllegalArgumentException(projectRelativePath + " is not under " + prefix);
    }
    configureAndCheck(fixture, projectRelativePath.substring(prefix.length()), markedUp);
  }

  public static void checkHighlighting(CodeInsightTestFixture fixture) throws Exception {
    ExpectedHighlightingData data = fixture.getExpectedHighlightingData();
    List<HighlightInfo> actual = new ArrayList<>();
    for (HighlightInfo info : fixture.doHighlighting()) {
      if (CHECKED_SEVERITIES.contains(info.getSeverity())) {
        actual.add(info);
      }
    }
    List<ExpectedHighlight> unmatchedExpected = new ArrayList<>();
    for (ExpectedHighlight expected : data.getExpected()) {
      if (!CHECKED_SEVERITIES.contains(expected.getSeverity())) {
        continue;
      }
      HighlightInfo match = null;
      for (HighlightInfo info : actual) {
        if (matches(expected, info)) {
          match = info;
          break;
        }
      }
      if (match == null) {
        unmatchedExpected.add(expected);
      }
      else {
        actual.remove(match);
      }
    }
    if (unmatchedExpected.isEmpty() && actual.isEmpty()) {
      return;
    }
    String text = data.getText();
    StringBuilder message = new StringBuilder("highlighting of " + fixture.getFile().getName() + " does not match the expected markup");
    if (!unmatchedExpected.isEmpty()) {
      message.append("\n  expected but not produced:");
      for (ExpectedHighlight expected : unmatchedExpected) {
        message.append("\n    ").append(expected);
      }
    }
    if (!actual.isEmpty()) {
      message.append("\n  produced but not expected:");
      for (HighlightInfo info : actual) {
        message.append("\n    <").append(info.getSeverity().getName()).append(" descr=\"")
          .append(info.getDescription() == null ? null : info.getDescription().get()).append("\"> at ")
          .append(info.getStartOffset()).append("..").append(info.getEndOffset()).append(" over '")
          .append(text, Math.max(0, info.getStartOffset()), Math.min(text.length(), info.getEndOffset())).append("'");
      }
    }
    message.append("\n  actual markup:\n").append(markup(text, fixture.doHighlighting()));
    throw new AssertionError(message.toString());
  }

  private static boolean matches(ExpectedHighlight expected, HighlightInfo info) {
    return expected.getSeverity().equals(info.getSeverity())
      && expected.getStartOffset() == info.getStartOffset()
      && expected.getEndOffset() == info.getEndOffset()
      && expected.getTag().startsWith("EOL") == info.isAfterEndOfLine()
      && descriptionMatches(expected.getDescription(), info.getDescription() == null ? null : info.getDescription().get());
  }

  public static boolean descriptionMatches(@Nullable String expected, @Nullable String actual) {
    if (expected == null || ExpectedHighlight.ANY_TEXT.equals(expected)) {
      return true;
    }
    if (actual == null) {
      return false;
    }
    return expected.equals(actual);
  }

  private static String markup(String text, List<HighlightInfo> infos) {
    List<HighlightInfo> sorted = new ArrayList<>();
    for (HighlightInfo info : infos) {
      if (CHECKED_SEVERITIES.contains(info.getSeverity())) {
        sorted.add(info);
      }
    }
    sorted.sort(Comparator.comparingInt(HighlightInfo::getStartOffset));
    StringBuilder sb = new StringBuilder();
    for (HighlightInfo info : sorted) {
      sb.append("    ").append(info.getSeverity().getName()).append(' ')
        .append(info.getDescription() == null ? null : info.getDescription().get())
        .append(" @").append(info.getStartOffset()).append(" '")
        .append(text, Math.max(0, info.getStartOffset()), Math.min(text.length(), info.getEndOffset())).append("'\n");
    }
    return sb.toString();
  }

  // ---------------------------------------------------------------- references

  public static @Nullable PsiElement resolve(PsiReference reference) {
    if (reference instanceof PsiPolyVariantReference polyVariantReference) {
      ResolveResult[] results = polyVariantReference.multiResolve(false);
      return results.length == 0 ? null : results[0].getElement();
    }
    return reference.resolve();
  }

  /**
   * The first reference in the file whose element contains the given text, at the offset into the text
   * ({@code -1}: its end).
   */
  public static PsiReference findReferenceByText(PsiFile file, String text, int shift) {
    List<PsiReference> references = findAllReferencesByText(file, text, shift);
    if (references.isEmpty()) {
      throw new AssertionError("no reference at '" + text + "'");
    }
    return references.get(0);
  }

  public static List<PsiReference> findAllReferencesByText(PsiFile file, String text, int shift) {
    return ReadAction.compute(() -> {
      String fileText = file.getText();
      List<PsiReference> result = new ArrayList<>();
      int index = fileText.indexOf(text);
      while (index >= 0) {
        int offset = shift < 0 ? index + text.length() + shift : index + shift;
        PsiElement element = file.findElementAt(offset);
        PsiReference reference = element == null ? null : element.findReferenceAt(offset - element.getTextRange().getStartOffset());
        if (reference == null) {
          reference = findInInjected(file, offset);
        }
        if (reference == null) {
          throw new AssertionError("can't find reference for '" + text + "' at " + offset);
        }
        result.add(reference);
        index = fileText.indexOf(text, index + 1);
      }
      return result;
    });
  }

  private static @Nullable PsiReference findInInjected(PsiFile file, int offset) {
    PsiElement injected = InjectedLanguageManager.getInstance(file.getProject()).findInjectedElementAt(file, offset);
    if (injected == null) {
      return null;
    }
    Document document = PsiDocumentManager.getInstance(file.getProject()).getDocument(injected.getContainingFile());
    if (!(document instanceof DocumentWindow documentWindow)) {
      return null;
    }
    int injectedOffset = documentWindow.hostToInjected(offset);
    return injected.findReferenceAt(injectedOffset - injected.getTextRange().getStartOffset());
  }

  /**
   * The element at the caret as the editor's target element: the target of the reference at the caret, else the named
   * element declared there.
   */
  public static PsiElement getElementAtCaret(CodeInsightTestFixture fixture) {
    int offset = fixture.getExpectedHighlightingData().getCaretOffset();
    PsiFile file = fixture.getFile();
    PsiElement element = ReadAction.compute(() -> {
      PsiReference reference = file.findReferenceAt(offset);
      if (reference == null && offset > 0) {
        reference = file.findReferenceAt(offset - 1);
      }
      PsiElement resolved = reference == null ? null : resolve(reference);
      if (resolved != null) {
        return resolved;
      }
      PsiElement leaf = file.findElementAt(offset);
      if (leaf == null) {
        return null;
      }
      PsiElement named = TargetElementUtil.getNamedElement(leaf, offset - leaf.getTextRange().getStartOffset());
      if (named != null) {
        return named;
      }
      return PsiTreeUtil.getParentOfType(leaf, PsiNamedElement.class, false);
    });
    return Objects.requireNonNull(element, "no element at the caret");
  }

  public static List<PsiReference> findUsages(PsiElement target) {
    return ReadAction.compute(() -> new ArrayList<>(ReferencesSearch.search(target).findAll()));
  }

  /**
   * Renames the target and every reference found to it (consulo-it can't run the RenameProcessor).
   */
  public static void rename(CodeInsightTestFixture fixture, PsiElement target, String newName) {
    Project project = fixture.getProject();
    List<PsiReference> usages = findUsages(target);
    project.getUIAccess().giveAndWait(() -> CommandProcessor.getInstance().newCommand().project(project).inWriteAction().run(() -> {
      for (PsiReference usage : usages) {
        usage.handleElementRename(newName);
      }
      ((PsiNamedElement)target).setName(newName);
      PsiDocumentManager documentManager = PsiDocumentManager.getInstance(project);
      documentManager.commitAllDocuments();
    }));
  }

  public static void runWriteCommand(Project project, Runnable runnable) {
    project.getUIAccess().giveAndWait(() -> CommandProcessor.getInstance().newCommand().project(project).inWriteAction().run(() -> {
      runnable.run();
      PsiDocumentManager.getInstance(project).commitAllDocuments();
    }));
  }

  public static String getText(PsiFile file) {
    return ReadAction.compute(() -> {
      Document document = PsiDocumentManager.getInstance(file.getProject()).getDocument(file);
      return document != null ? document.getText() : file.getText();
    });
  }

  public static PsiFile findFile(CodeInsightTestFixture fixture, String projectRelativePath) {
    return ReadAction.compute(() -> {
      VirtualFile file = fixture.getProjectRoot().findFileByRelativePath(projectRelativePath);
      Objects.requireNonNull(file, projectRelativePath);
      return Objects.requireNonNull(PsiManager.getInstance(fixture.getProject()).findFile(file), projectRelativePath);
    });
  }

  public static String lineText(Document document, int offset) {
    int line = document.getLineNumber(offset);
    return document.getText(new TextRange(document.getLineStartOffset(line), document.getLineEndOffset(line)));
  }
}
