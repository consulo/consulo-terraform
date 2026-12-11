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
package org.intellij.terraform.it.hil;

import consulo.application.ReadAction;
import consulo.document.Document;
import consulo.it.CodeInsightTestFixture;
import consulo.language.editor.FileModificationService;
import consulo.language.editor.annotation.HighlightSeverity;
import consulo.language.editor.folding.FoldingBuilder;
import consulo.language.editor.folding.FoldingDescriptor;
import consulo.language.editor.folding.LanguageFolding;
import consulo.language.editor.navigation.GotoDeclarationHandler;
import consulo.language.editor.impl.internal.inspection.scheme.InspectionProfileImpl;
import consulo.language.editor.inspection.InspectionTool;
import consulo.language.editor.inspection.scheme.InspectionProjectProfileManager;
import consulo.language.editor.intention.IntentionAction;
import consulo.language.editor.rawHighlight.HighlightInfo;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiPolyVariantReference;
import consulo.language.psi.PsiReference;
import consulo.language.psi.ResolveResult;
import consulo.project.Project;
import consulo.undoRedo.CommandProcessor;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * What the HIL/OpenTofu/Terragrunt/stack/test integration tests need on top of consulo-it: enabling inspections that
 * are off by default, a {@code checkHighlighting(warnings, infos, weakWarnings)} that also fails on unexpected
 * highlights of the checked severities without markup, quick fixes at the caret (consulo-it has no editor: inspection
 * fixes are invoked directly with a null editor) and resource loading.
 */
public final class HilItTestUtil {
  private HilItTestUtil() {
  }

  @SafeVarargs
  public static void enableInspections(CodeInsightTestFixture fixture, Class<? extends InspectionTool>... inspections) {
    Project project = fixture.getProject();
    fixture.enableInspections(inspections);
    InspectionProfileImpl profile = (InspectionProfileImpl)InspectionProjectProfileManager.getInstance(project).getCurrentProfile();
    for (Class<? extends InspectionTool> inspection : inspections) {
      profile.enableTool(fixture.getInspectionToolWrapper(inspection).getShortName(), project);
    }
  }

  public static void checkHighlighting(CodeInsightTestFixture fixture) throws Exception {
    checkHighlighting(fixture, true, false, true);
  }

  /**
   * Like the light fixture's {@code checkHighlighting(checkWarnings, checkInfos, checkWeakWarnings)}: errors are always
   * checked, the other severities only when asked for.
   */
  public static List<HighlightInfo> checkHighlighting(CodeInsightTestFixture fixture,
                                                      boolean checkWarnings,
                                                      boolean checkInfos,
                                                      boolean checkWeakWarnings) throws Exception {
    List<HighlightInfo> infos = fixture.doHighlighting();
    Set<HighlightSeverity> checked = new HashSet<>();
    checked.add(HighlightSeverity.ERROR);
    if (checkWarnings) checked.add(HighlightSeverity.WARNING);
    if (checkInfos) checked.add(HighlightSeverity.INFORMATION);
    if (checkWeakWarnings) checked.add(HighlightSeverity.WEAK_WARNING);
    List<HighlightInfo> relevant = new ArrayList<>();
    for (HighlightInfo info : infos) {
      if (checked.contains(info.getSeverity())) {
        relevant.add(info);
      }
    }
    // consulo-it compares only the severities with markup (and errors): the remaining checked ones must be absent
    Set<HighlightSeverity> withMarkup = new HashSet<>();
    fixture.getExpectedHighlightingData().getExpected().forEach(e -> withMarkup.add(e.getSeverity()));
    withMarkup.add(HighlightSeverity.ERROR);
    List<String> unexpected = new ArrayList<>();
    for (HighlightInfo info : relevant) {
      if (!withMarkup.contains(info.getSeverity())) {
        unexpected.add("<" + info.getSeverity().getName() + " descr=\"" + (info.getDescription() == null ? null : info.getDescription().get())
                       + "\"> at " + info.getStartOffset() + ".." + info.getEndOffset());
      }
    }
    fixture.getExpectedHighlightingData().checkResult(relevant);
    assertEquals(List.of(), unexpected, "produced but not expected");
    return infos;
  }

  /**
   * The quick fixes and intentions with the given text registered by the highlighting over the caret.
   */
  public static List<IntentionAction> findIntentionsAtCaret(CodeInsightTestFixture fixture, String text) throws Exception {
    int caret = fixture.getExpectedHighlightingData().getCaretOffset();
    List<IntentionAction> actions = new ArrayList<>();
    for (HighlightInfo info : fixture.doHighlighting()) {
      if (info.getStartOffset() <= caret && caret <= info.getEndOffset()) {
        info.forEachQuickFix((action, range) -> {
          if (text.equals(ReadAction.compute(() -> action.getText().get())) && !actions.contains(action)) {
            actions.add(action);
          }
        });
      }
    }
    return actions;
  }

  public static IntentionAction findSingleIntention(CodeInsightTestFixture fixture, String text) throws Exception {
    List<IntentionAction> actions = findIntentionsAtCaret(fixture, text);
    assertEquals(1, actions.size(), "intentions '" + text + "' at the caret: " + actions);
    return actions.get(0);
  }

  public static void launchAction(CodeInsightTestFixture fixture, IntentionAction action) {
    Project project = fixture.getProject();
    PsiFile file = fixture.getFile();
    Document document = fixture.getDocument();
    project.getUIAccess().giveAndWait(() -> CommandProcessor.getInstance().newCommand().project(project).inWriteAction().run(() -> {
      action.invoke(project, null, file);
      PsiDocumentManager documentManager = PsiDocumentManager.getInstance(project);
      documentManager.doPostponedOperationsAndUnblockDocument(document);
      documentManager.commitAllDocuments();
    }));
  }

  public static boolean isFileModificationServiceAvailable(CodeInsightTestFixture fixture) {
    try {
      fixture.getProject().getApplication().getInstance(FileModificationService.class);
      return true;
    }
    catch (IllegalArgumentException e) {
      return false;
    }
  }

  public static String getText(CodeInsightTestFixture fixture) {
    Document document = fixture.getDocument();
    return ReadAction.compute(document::getText);
  }

  /**
   * The target of the reference at the caret, like the light fixture's {@code getElementAtCaret()} (the first valid
   * target of a poly-variant reference that doesn't resolve to a single element).
   */
  public static PsiElement getElementAtCaret(CodeInsightTestFixture fixture) {
    PsiReference reference = fixture.getReferenceAtCaretPositionWithAssertion();
    PsiElement element = ReadAction.compute(() -> resolve(reference));
    if (element == null) {
      throw new AssertionError("element at caret not found: " + reference + " doesn't resolve");
    }
    return element;
  }

  public static @Nullable PsiElement resolve(PsiReference reference) {
    PsiElement resolved = reference.resolve();
    if (resolved != null) {
      return resolved;
    }
    if (reference instanceof PsiPolyVariantReference polyVariantReference) {
      ResolveResult[] results = polyVariantReference.multiResolve(false);
      for (ResolveResult result : results) {
        if (result.isValidResult()) {
          return result.getElement();
        }
      }
      return null;
    }
    return reference.resolve();
  }

  /**
   * The text with {@code <fold text='placeholder'>} markup of the folding regions of the configured file.
   */
  public static String getFoldingDescription(CodeInsightTestFixture fixture) {
    PsiFile file = fixture.getFile();
    Document document = fixture.getDocument();
    return ReadAction.compute(() -> {
      FoldingBuilder builder = Objects.requireNonNull(FoldingBuilder.forLanguageComposite(file.getLanguage()));
      FoldingDescriptor[] descriptors = LanguageFolding.buildFoldingDescriptors(builder, file, document, false);
      record Border(int offset, boolean open, int otherEnd, String text) {
      }
      List<Border> borders = new ArrayList<>();
      for (FoldingDescriptor descriptor : descriptors) {
        String placeholder = descriptor.getPlaceholderText();
        if (placeholder == null) {
          placeholder = builder.getPlaceholderText(descriptor.getElement());
        }
        if (placeholder == null) {
          placeholder = "...";
        }
        int start = descriptor.getRange().getStartOffset();
        int end = descriptor.getRange().getEndOffset();
        borders.add(new Border(start, true, end, "<fold text='" + placeholder + "'>"));
        borders.add(new Border(end, false, start, "</fold>"));
      }
      // at an offset the regions that end close first (the inner one first), then the regions that start open (the
      // outer one first)
      borders.sort(Comparator.comparingInt(Border::offset)
                     .thenComparing(Border::open)
                     .thenComparing((a, b) -> Integer.compare(b.otherEnd(), a.otherEnd())));
      String text = document.getText();
      StringBuilder result = new StringBuilder();
      int position = 0;
      for (Border border : borders) {
        result.append(text, position, border.offset());
        result.append(border.text());
        position = border.offset();
      }
      result.append(text.substring(position));
      return result.toString();
    });
  }

  /**
   * What go to declaration finds at the caret without an editor: the targets of the {@link GotoDeclarationHandler}s
   * for the leaf at the caret, else the target of the reference at the caret. A single target or null, like
   * {@code GotoDeclarationAction.findTargetElement}.
   */
  public static @Nullable PsiElement findGotoDeclarationTarget(CodeInsightTestFixture fixture) {
    PsiFile file = fixture.getFile();
    int offset = fixture.getExpectedHighlightingData().getCaretOffset();
    return ReadAction.compute(() -> {
      PsiElement elementAt = file.findElementAt(offset);
      for (GotoDeclarationHandler handler : fixture.getProject().getApplication().getExtensionList(GotoDeclarationHandler.class)) {
        @SuppressWarnings("DataFlowIssue")
        @Nullable PsiElement[] targets = handler.getGotoDeclarationTargets(elementAt, offset, null);
        if (targets != null && targets.length > 0) {
          return targets.length == 1 ? targets[0] : null;
        }
      }
      PsiReference reference = file.findReferenceAt(offset);
      return reference == null ? null : reference.resolve();
    });
  }

  public static String loadText(String resourcePath) throws IOException {
    try (InputStream stream = HilItTestUtil.class.getResourceAsStream("/" + resourcePath)) {
      Objects.requireNonNull(stream, resourcePath);
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
  }
}
