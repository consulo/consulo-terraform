// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import consulo.application.ReadAction;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.editor.internal.CopyReferenceUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiReference;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.terraform.config.psi.TfElementGenerator;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementGenerator;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ExtendWith(HeadlessProjectExtension.class)
public class CopyReferenceTest {
  private HCLElementGenerator myElementGenerator;

  private void setUp(CodeInsightTestFixture fixture) {
    myElementGenerator = new TfElementGenerator(fixture.getProject());
  }

  @Test
  public void testResourceDefinitionBlock(CodeInsightTestFixture fixture) {
    setUp(fixture);
    ReadAction.run(() -> {
      HCLBlock block = (HCLBlock)myElementGenerator.createDummyFile("resource 'A' 'B' {}").getFirstChild();
      checkFQN("A.B", block);
    });
  }

  @Test
  public void testResourceUsageInDependsOn(CodeInsightTestFixture fixture) {
    setUp(fixture);
    ReadAction.run(() -> {
      PsiFile file = myElementGenerator.createDummyFile("resource x y {}\nresource a b {depends_on=['x.y']}");
      checkFQN("x.y", dependsOnValue(file));
    });
  }

  @Test
  public void testDataSourceUsageInDependsOn(CodeInsightTestFixture fixture) {
    setUp(fixture);
    ReadAction.run(() -> {
      PsiFile file = myElementGenerator.createDummyFile("data x y {}\nresource a b {depends_on=['data.x.y']}");
      checkFQN("data.x.y", dependsOnValue(file));
    });
  }

  private static HCLExpression dependsOnValue(PsiFile file) {
    HCLBlock[] blocks = PsiTreeUtil.getChildrenOfType(file, HCLBlock.class);
    assertNotNull(blocks);
    HCLObject object = blocks[1].getObject();
    assertNotNull(object);
    HCLProperty property = object.findProperty("depends_on");
    assertNotNull(property);
    HCLArray array = (HCLArray)(property.getValue());
    assertNotNull(array);
    List<HCLExpression> valueList = array.getElements();
    assertNotNull(valueList);
    HCLExpression value = valueList.get(0);
    assertNotNull(value);
    return value;
  }

  private static void checkFQN(String expected, PsiElement element) {
    String fqn = CopyReferenceUtil.elementToFqn(element, null);
    // Emulate logic from CopyReferenceAction which uses Editor internally
    if (fqn == null) {
      PsiReference[] references = element.getReferences();
      for (PsiReference reference : references) {
        PsiElement resolve = reference.resolve();
        if (resolve != null) {
          fqn = CopyReferenceUtil.elementToFqn(resolve, null);
          if (fqn != null) break;
        }
      }
    }
    assertEquals(expected, fqn);
  }
}
