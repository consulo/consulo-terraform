// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import consulo.application.ReadAction;
import consulo.document.Document;
import consulo.document.FileDocumentManager;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.Language;
import consulo.language.ast.ASTNode;
import consulo.language.ast.TokenType;
import consulo.language.file.FileViewProvider;
import consulo.language.impl.ast.CompositeElement;
import consulo.language.impl.ast.RecursiveTreeElementWalkingVisitor;
import consulo.language.impl.ast.TreeElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiErrorElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hcl.psi.common.ParameterList;
import org.intellij.terraform.hil.psi.TypeCachedValueProvider;
import org.intellij.terraform.it.TfItTestUtil;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Objects;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The file is parsed in the project (its document gives the line numbers). The original class is abstract (it has
 * no subclass and runs nothing); the port runs its tests.
 */
@SuppressWarnings("unused")
@ExtendWith(HeadlessProjectExtension.class)
public class TfExpressionTypesTest {
  private static final String BASE_PATH = "terraform/types/";

  @Test
  public void testForListExpression(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "ForListExpression");
  }

  @Test
  public void testForObjectExpression(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "ForObjectExpression");
  }

  @Test
  public void testVariablesAndLocals(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "VariablesAndLocals");
  }

  @Test
  public void testComplexVariables(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "ComplexVariables");
  }

  @Test
  public void testVariablesAndLocalsSelect(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "VariablesAndLocalsSelect");
  }

  @Test
  @Disabled(TfInspectionsTest.NO_PROVIDER_SCHEMAS)
  public void testResources(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "Resources");
  }

  @Test
  public void testVariableWithOptionalAttribute(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "VariableWithOptionalAttribute");
  }

  //region helpers
  protected void doTest(CodeInsightTestFixture fixture, String name) throws Exception {
    PsiFile file = fixture.configureByText(name + ".tf", TfItTestUtil.loadText(BASE_PATH + name + ".tf"));
    String expected = TfItTestUtil.loadText(BASE_PATH + name + ".txt");
    ReadAction.run(() -> doCheckResult(file, expected));
    ReadAction.run(() -> assertTrue(PsiTreeUtil.findChildrenOfType(file, PsiErrorElement.class).isEmpty(),
                                    () -> "error elements in " + name));
  }

  private static void doCheckResult(PsiFile file, String expected) {
    FileViewProvider provider = file.getViewProvider();
    Set<Language> languages = provider.getLanguages();
    assertEquals(1, languages.size());

    StringBuilder buffer = new StringBuilder();
    final ASTNode node = file.getNode();
    assertNotNull(node);
    assertInstanceOf(TreeElement.class, node);
    ((TreeElement)node).acceptTree(new TreeToBuffer(node, buffer));
    String actual = buffer.toString().trim();
    assertEquals(expected.trim(), actual);
  }

  private static class TreeToBuffer extends RecursiveTreeElementWalkingVisitor {
    private final StringBuilder buffer;
    private int indent;
    private boolean myOut = true;

    TreeToBuffer(ASTNode node, StringBuilder buffer) {
      this.buffer = buffer;
      this.indent = 0;
    }

    @Override
    protected void visitNode(TreeElement root) {
      if (isStartNode(root)) {
        myOut = true;
      }
      else if (isStopNode(root)) {
        myOut = false;
      }
      if (shouldSkipNode(root)) {
        indent += 2;
        return;
      }
      if (!myOut) {
        indent += 2;
        super.visitNode(root);
        return;
      }

      buffer.append(" ".repeat(indent));
      PsiElement psiElement = root.getPsi();

      if (root instanceof CompositeElement) {
        buffer.append(Objects.requireNonNullElseGet(psiElement, root::getElementType));
      }
      else {
        final String text = fixWhiteSpaces(root.getText());
        buffer.append(root).append("('").append(text).append("')");
      }
      if (psiElement instanceof BaseExpression && !(psiElement instanceof ParameterList)) {
        HclType type = TypeCachedValueProvider.getType((BaseExpression)psiElement);
        if (type != null) {
          buffer.append(" - ").append(type.getPresentableText());
        }
      }
      if (psiElement instanceof HCLProperty || psiElement instanceof HCLBlock) {
        Document document = FileDocumentManager.getInstance().getDocument(psiElement.getContainingFile().getVirtualFile());
        assertNotNull(document);
        buffer.append(" at line ").append(document.getLineNumber(root.getStartOffset()) + 1);
      }
      buffer.append("\n");
      indent += 2;
      if (root instanceof CompositeElement && root.getFirstChildNode() == null) {
        buffer.append(" ".repeat(indent));
        buffer.append("<empty list>\n");
      }

      super.visitNode(root);
    }

    private static boolean isStartNode(TreeElement root) {
      return HCLTokenTypes.HCL_COMMENTARIES.contains(root.getElementType()) && root.textMatches("#start");
    }

    private static boolean isStopNode(TreeElement root) {
      return HCLTokenTypes.HCL_COMMENTARIES.contains(root.getElementType()) && root.textMatches("#stop");
    }

    protected boolean shouldSkipNode(TreeElement node) {
      return node.getElementType() == TokenType.WHITE_SPACE || !(node instanceof CompositeElement);
    }

    @Override
    protected void elementFinished(ASTNode e) {
      indent -= 2;
    }
  }

  private static String fixWhiteSpaces(String text) {
    return text.replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
  }
  //endregion helpers
}
