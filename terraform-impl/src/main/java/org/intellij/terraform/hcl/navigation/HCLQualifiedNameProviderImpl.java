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
package org.intellij.terraform.hcl.navigation;

import consulo.annotation.component.ExtensionImpl;
import consulo.codeEditor.Editor;
import consulo.codeEditor.util.EditorModificationUtil;
import consulo.language.editor.QualifiedNameProvider;
import consulo.language.psi.PsiElement;
import consulo.project.Project;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.jspecify.annotations.Nullable;

/**
 * {@code QualifiedNameProvider} extension for HCL; the static helpers live in {@link HCLQualifiedNameProvider}
 * (a Java class cannot have both a static and an instance {@code getQualifiedName(PsiElement)}).
 */
@ExtensionImpl
public class HCLQualifiedNameProviderImpl implements QualifiedNameProvider {
  @Override
  public @Nullable PsiElement adjustElementToCopy(PsiElement element) {
    return element instanceof HCLElement ? element : null;
  }

  @Override
  public @Nullable String getQualifiedName(PsiElement element) {
    return HCLQualifiedNameProvider.getQualifiedName(element);
  }

  @Override
  public @Nullable PsiElement qualifiedNameToElement(String fqn, Project project) {
    // TODO: Implement: Search all models for resource/provider/etc
    return null;
  }

  @Override
  public void insertQualifiedName(String fqn, PsiElement element, Editor editor, Project project) {
    EditorModificationUtil.insertStringAtCaret(editor, fqn);
  }
}
