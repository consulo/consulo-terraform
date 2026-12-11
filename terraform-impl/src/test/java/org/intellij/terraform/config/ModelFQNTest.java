// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.project.Project;
import consulo.test.junit.impl.extension.ConsuloProjectLoader;
import org.intellij.terraform.config.psi.TfElementGenerator;
import org.intellij.terraform.hcl.navigation.HCLQualifiedNameProvider;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementGenerator;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ExtendWith(ConsuloProjectLoader.class)
public class ModelFQNTest {
  private HCLElementGenerator myElementGenerator;

  @BeforeEach
  public void setUp(Project project) {
    myElementGenerator = new TfElementGenerator(project);
  }

  @Test
  public void testResourceDefinitionBlock() throws Exception {
    HCLBlock block = (HCLBlock) myElementGenerator.createDummyFile("resource 'A' 'B' {}").getFirstChild();
    checkFQN("resource.A", block);
  }

  @Test
  public void testDataSourceDefinitionBlock() throws Exception {
    HCLBlock block = (HCLBlock) myElementGenerator.createDummyFile("data 'A' 'B' {}").getFirstChild();
    checkFQN("data.A", block);
  }

  @Test
  public void testProviderDefinitionBlock() throws Exception {
    HCLBlock block = (HCLBlock) myElementGenerator.createDummyFile("provider 'X' {}").getFirstChild();
    checkFQN("provider.X", block);
  }

  @Test
  public void testDataSourceInnerBlock() throws Exception {
    PsiFile file = myElementGenerator.createDummyFile("""
                                                        data "consul_keys" "demo" {
                                                          var {
                                                          }
                                                        }
                                                        """);
    HCLBlock[] blocks = PsiTreeUtil.getChildrenOfType(file, HCLBlock.class);
    assertNotNull(blocks);
    HCLObject object = blocks[0].getObject();
    assertNotNull(object);
    HCLBlock vars = PsiTreeUtil.getChildOfType(object, HCLBlock.class);
    assertNotNull(vars);
    checkFQN("data.consul_keys.var", vars);
  }

  private void checkFQN(String expected, @Nullable PsiElement element) {
    String fqn = HCLQualifiedNameProvider.getQualifiedModelName(element);
    assertEquals(expected, fqn);
  }
}
