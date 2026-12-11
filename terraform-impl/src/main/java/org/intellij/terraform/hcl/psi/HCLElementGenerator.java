// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi;

import consulo.language.impl.DebugUtil;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileFactory;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.project.Project;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.hcl.HclFileType;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author Mikhail Golubev
 * @author Vladislav Rassokhin
 */
public class HCLElementGenerator {
  private final Project project;

  public HCLElementGenerator(Project project) {
    this.project = project;
  }

  /**
   * Create lightweight in-memory {@link org.intellij.terraform.hcl.psi.HCLFile} filled with `content`.
   *
   * @param content content of the file to be created
   * @return created file
   */
  public PsiFile createDummyFile(String content) {
    PsiFileFactory psiFileFactory = PsiFileFactory.getInstance(project);
    PsiFile psiFile = psiFileFactory.createFileFromText("dummy." + HclFileType.INSTANCE.getDefaultExtension(), HclFileType.INSTANCE, content);
    if (PsiTreeUtil.hasErrorElements(psiFile)) {
      throw new IllegalStateException("PsiFile contains PsiErrorElement: " + DebugUtil.psiToString(psiFile, true, true) +
                                      "\n---\nError content: " + content);
    }
    return psiFile;
  }

  /**
   * Create HCL value from supplied content.
   *
   * @param content properly escaped text of HCL value, e.g. Java literal `&quot;\&quot;new\\nline\&quot;&quot;` if you want to create string literal
   * @param <T>     type of the HCL value desired
   * @return element created from given text
   * @see #createStringLiteral
   */
  @SuppressWarnings("unchecked")
  public <T extends HCLExpression> T createValue(String content) {
    HCLProperty property = createProperty("foo", content);
    return (T)property.getValue();
  }

  public HCLObject createObject(String content) {
    PsiFile file = createDummyFile("foo {\n" + content + "\n}");
    HCLBlock block = (HCLBlock)Objects.requireNonNull(file.getFirstChild());
    HCLObject object = block.getObject();
    assert object != null;
    return object;
  }

  public HCLObject createObject() {
    return createObject(Map.of());
  }

  public HCLObject createObject(Map<String, String> properties) {
    String propertiesString = properties.entrySet().stream()
      .map(e -> createPropertyString(e.getKey(), e.getValue()))
      .collect(Collectors.joining("\n"));
    return createObject(propertiesString);
  }

  public HCLStringLiteral createStringLiteral(String unescapedContent) {
    return createStringLiteral(unescapedContent, '"');
  }

  /**
   * Create HCL string literal from supplied *unescaped* content.
   *
   * @param unescapedContent unescaped content of string literal, e.g. Java literal `&quot;new\nline&quot;` (compare with {@link #createValue}).
   * @return HCL string literal created from given text
   */
  public HCLStringLiteral createStringLiteral(String unescapedContent, @Nullable Character quoteSymbol) {
    StringBuilder sb = new StringBuilder();
    if (quoteSymbol == null) {
      if (unescapedContent.length() < 2) throw new IllegalArgumentException();
      sb.append(unescapedContent.charAt(0));
      sb.append(StringUtil.escapeStringCharacters(unescapedContent.substring(1, unescapedContent.length() - 1)));
      sb.append(unescapedContent.charAt(unescapedContent.length() - 1));
    }
    else {
      sb.append(quoteSymbol.charValue());
      sb.append(StringUtil.escapeStringCharacters(unescapedContent));
      sb.append(quoteSymbol.charValue());
    }
    return createValue(sb.toString());
  }

  public HCLProperty createProperty(String name, String value) {
    String s = createPropertyString(name, value);
    PsiFile file = createDummyFile(s);
    return (HCLProperty)Objects.requireNonNull(file.getFirstChild());
  }

  public String createPropertyString(String name, String value) {
    String s;
    if (!isIdentifier(name)) {
      s = "\"" + name + "\" = " + value;
    }
    else {
      s = name + " = " + value;
    }
    return s;
  }

  protected boolean isIdentifier(String name) {
    return name.matches("\\w+") && !Character.isDigit(name.charAt(0));
  }

  public HCLBlock createBlock(String name) {
    String start = !isIdentifier(name) ? '"' + name + '"' : name;
    PsiFile file = createDummyFile(start + " {}");
    return (HCLBlock)Objects.requireNonNull(file.getFirstChild());
  }

  public HCLIdentifier createIdentifier(String name) {
    PsiFile file = createDummyFile(name + "=true");
    HCLProperty property = (HCLProperty)Objects.requireNonNull(file.getFirstChild());
    return (HCLIdentifier)property.getNameElement();
  }

  public HCLExpression createPropertyKey(String name) {
    PsiFile file = createDummyFile("x={" + name + "=true}");
    HCLObject obj = (HCLObject)Objects.requireNonNull(((HCLProperty)Objects.requireNonNull(file.getFirstChild())).getValue());
    HCLProperty property = (HCLProperty)Objects.requireNonNull(Objects.requireNonNull(obj.getFirstChild()).getNextSibling());
    return property.getNameElement();
  }

  public HCLHeredocContent createHeredocContent(List<String> lines) {
    return createHeredocContent(lines, true, false, 0);
  }

  public HCLHeredocContent createHeredocContent(List<String> lines, boolean appendNewlines) {
    return createHeredocContent(lines, appendNewlines, false, 0);
  }

  public HCLHeredocContent createHeredocContent(List<String> lines, boolean appendNewlines, boolean indented) {
    return createHeredocContent(lines, appendNewlines, indented, 0);
  }

  public HCLHeredocContent createHeredocContent(List<String> lines, boolean appendNewlines, boolean indented, int endIndent) {
    StringBuilder text = new StringBuilder();
    text.append("x=<<");
    if (indented) text.append('-');
    text.append("___EOF___\n");
    for (String l : lines) {
      text.append(l);
      if (appendNewlines && !l.endsWith("\n")) {
        text.append('\n');
      }
    }
    text.append(" ".repeat(endIndent));
    text.append("___EOF___");
    PsiFile file = createDummyFile(text.toString());
    HCLProperty property = (HCLProperty)Objects.requireNonNull(file.getFirstChild());
    return ((HCLHeredocLiteral)property.getValue()).getContent();
  }
}
