// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.psi;

import consulo.language.impl.DebugUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileFactory;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.project.Project;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.ProviderType;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLElementGenerator;
import org.intellij.terraform.hcl.psi.HCLLiteral;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hil.psi.ILExpression;
import org.intellij.terraform.hil.psi.ILLiteralExpression;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class TfElementGenerator extends HCLElementGenerator {
  private final Project project;

  public TfElementGenerator(Project project) {
    super(project);
    this.project = project;
  }

  public Project getProject() {
    return project;
  }

  private PsiFile createDummyFile(String content, @Nullable PsiFile original) {
    PsiFileFactory psiFileFactory = PsiFileFactory.getInstance(project);
    PsiFile psiFile;
    if (original != null) {
      psiFile = psiFileFactory.createFileFromText("dummy." + original.getFileType().getDefaultExtension(), original.getFileType(), content);
      //The same as the platform PsiFileFactoryImpl.createFileFromText(CharSequence, PsiFile)
      psiFile.putUserData(PsiFileFactory.ORIGINAL_FILE, original);
    }
    else {
      psiFile = psiFileFactory.createFileFromText("dummy." + TerraformFileType.INSTANCE.getDefaultExtension(), TerraformFileType.INSTANCE, content);
    }
    if (PsiTreeUtil.hasErrorElements(psiFile)) {
      throw new IllegalStateException("PsiFile contains PsiErrorElement: " + DebugUtil.psiToString(psiFile, false, true));
    }
    return psiFile;
  }

  @Override
  public PsiFile createDummyFile(String content) {
    return createDummyFile(content, null);
  }

  public HCLBlock createBlock(String name, Map<String, String> properties, String... namedElements) {
    return createBlock(name, properties, namedElements, null);
  }

  public HCLBlock createBlock(String name, Map<String, String> properties, String[] namedElements, @Nullable PsiFile original) {
    String nameString = !isIdentifier(name) ? '"' + name + '"' : name;
    List<String> types = new ArrayList<>(namedElements.length);
    for (String str : namedElements) {
      if (StringUtil.isQuotedString(str)) {
        types.add(str);
      }
      else {
        StringBuilder builder = new StringBuilder(str);
        StringUtil.quote(builder, '"');
        types.add(builder.toString());
      }
    }
    String typeString = String.join(" ", types);
    List<String> propertyStrings = new ArrayList<>(properties.size());
    for (Map.Entry<String, String> entry : properties.entrySet()) {
      propertyStrings.add(createPropertyString(entry.getKey(), "\"" + StringUtil.unquoteString(entry.getValue()) + "\""));
    }
    String propertiesString = "\t" + String.join("\n", propertyStrings);
    String content = nameString + " " + typeString + " {\n" +
                     propertiesString + "\n" +
                     "}";
    PsiFile file = createDummyFile(content, original);
    return (HCLBlock)Objects.requireNonNull(file.getFirstChild());
  }

  private HCLProperty createObjectProperty(String name, String value) {
    String s = name + " = " + value;
    PsiFile file = createDummyFile(s);
    HCLProperty property = PsiTreeUtil.getChildOfType(file, HCLProperty.class);
    if (property == null) {
      throw new IllegalStateException("No property created for: " + s);
    }
    return property;
  }

  public HCLProperty createRequiredProviderProperty(ProviderType provider) {
    Map<String, String> map = new LinkedHashMap<>();
    map.put("source", "\"" + provider.getFullName() + "\"");
    map.put("version", "\"" + provider.getVersion() + "\"");
    HCLObject providerObject = createObject(map);
    return createObjectProperty(provider.getType(), providerObject.getText());
  }

  public HCLBlock createVariable(String name, @Nullable HclType type, ILExpression initializer) {
    // TODO: Improve
    String value;
    if (initializer instanceof ILLiteralExpression) {
      value = initializer.getText();
    }
    else {
      value = "\"${" + initializer.getText() + "}\"";
    }
    return createVariable(name, type, value);
  }

  public HCLBlock createVariable(String name, @Nullable HclType type, String value) {
    StringBuilder content = new StringBuilder();
    content.append("variable \"").append(name).append("\" {");
    String typeName = type == null ? null : type.getPresentableText().toLowerCase(Locale.getDefault());
    if (typeName != null) {
      content.append("\n  type=").append(typeName);
    }
    content.append("\n  default=").append(value).append("\n}");
    PsiFile file = createDummyFile(content.toString());
    return (HCLBlock)Objects.requireNonNull(file.getFirstChild());
  }

  public PsiElement createVariable(String name, @Nullable HclType type, HCLElement initializer) {
    // TODO: Improve
    String value;
    if (initializer instanceof HCLLiteral) {
      value = initializer.getText();
    }
    else {
      value = initializer.getText();
    }
    return createVariable(name, type, value);
  }
}
