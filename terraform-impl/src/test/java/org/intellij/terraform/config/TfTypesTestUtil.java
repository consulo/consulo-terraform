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
package org.intellij.terraform.config;

import consulo.document.util.TextRange;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileFactory;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import org.intellij.terraform.config.inspection.TypeSpecificationValidator;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.jspecify.annotations.Nullable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Parses {@code x=<type>} as a Terraform file and evaluates the type specification, as the type tests do.
 */
final class TfTypesTestUtil {
  private TfTypesTestUtil() {
  }

  static @Nullable HclType getTypeFromString(Project project, String input) {
    TypeSpecificationValidator validator = new TypeSpecificationValidator(null, true, true) {
      @Override
      protected @Nullable HclType error(PsiElement element, LocalizeValue description, @Nullable TextRange range) {
        fail("Error at element '" + element.getText() + "': " + description.getKey().map(Object::toString).orElse(description.get()));
        return null;
      }
    };
    String text = "x=" + input;
    PsiFile psiFile = PsiFileFactory.getInstance(project).createFileFromText("a.tf", TerraformFileType.INSTANCE, text);
    assertEquals(TerraformLanguage.INSTANCE, psiFile.getLanguage());
    PsiElement root = psiFile.getFirstChild();
    assertNotNull(root);
    assertInstanceOf(HCLProperty.class, root);
    HCLExpression value = ((HCLProperty)root).getValue();
    assertNotNull(value);
    assertInstanceOf(BaseExpression.class, value);
    return validator.getType(value);
  }
}
