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

import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjects;
import consulo.language.Language;
import consulo.language.template.TemplateDataLanguageMappings;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

/**
 * {@code withDataLanguageForFile} of the original tests. The file is configured again after the mapping changes, so the
 * fixture acts on the PSI of the new data language.
 */
final class TftplTestUtils {
  private TftplTestUtils() {
  }

  interface ThrowingRunnable {
    void run() throws Exception;
  }

  static void withDataLanguageForFile(CodeInsightTestFixture fixture, String fileName, String markedUpText, Language language,
                                      ThrowingRunnable test) throws Exception {
    Project project = fixture.getProject();
    VirtualFile virtualFile = fixture.getFile().getVirtualFile();
    try {
      setMapping(project, virtualFile, language);
      fixture.configureByText(fileName, markedUpText);
      test.run();
    }
    finally {
      setMapping(project, virtualFile, null);
    }
  }

  private static void setMapping(Project project, VirtualFile virtualFile, @Nullable Language language) throws Exception {
    project.getUIAccess().giveAndWait(() -> TemplateDataLanguageMappings.getInstance(project).setMapping(virtualFile, language));
    HeadlessProjects.awaitIdle(project);
  }
}
