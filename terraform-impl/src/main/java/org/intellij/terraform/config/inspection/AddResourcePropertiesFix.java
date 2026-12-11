// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.ast.TokenType;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.psi.PsiElement;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.util.lang.Pair;
import org.intellij.terraform.config.codeinsight.ResourcePropertyInsertHandler;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.config.psi.TfElementGenerator;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class AddResourcePropertiesFix implements LocalQuickFix {
  private final Collection<PropertyOrBlockType> add;

  public AddResourcePropertiesFix(Collection<PropertyOrBlockType> add) {
    this.add = add;
  }

  public Collection<PropertyOrBlockType> getAdd() {
    return add;
  }

  @Override
  public LocalizeValue getName() {
    return HCLLocalize.missingResourcePropertyInspectionAddPropertiesQuickFixName();
  }

  @Override
  @RequiredReadAction
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    PsiElement psiElement = descriptor.getPsiElement();
    if (psiElement == null || !(psiElement.getParent() instanceof HCLBlock element)) return;
    HCLObject obj = element.getObject();
    if (obj == null) return;
    TfElementGenerator generator = new TfElementGenerator(project);
    List<PsiElement> elements = new ArrayList<>(add.size());
    for (PropertyOrBlockType it : add) {
      if (it instanceof PropertyType propertyType) {
        HclType type = propertyType.getType();
        // TODO: Use property 'default' value
        Pair<String, Integer> placeholder = ResourcePropertyInsertHandler.INSTANCE.getPlaceholderValue(type);
        String value;
        if (placeholder != null) {
          value = placeholder.getFirst();
        }
        else if (Types.Boolean.equals(type)) {
          value = "false";
        }
        else if (Types.Number.equals(type)) {
          value = "0";
        }
        else if (Types.Null.equals(type)) {
          value = "null";
        }
        else {
          value = "\"\"";
        }

        Pair<String, Integer> proposed =
          ResourcePropertyInsertHandler.INSTANCE.getProposedValueFromModelAndHint(propertyType, ExtensionsKt.getTerraformModule(element));
        if (proposed != null) {
          value = proposed.getFirst();
        }

        elements.add(generator.createProperty(it.getName(), value));
      }
      else {
        elements.add(generator.createBlock(it.getName()));
      }
    }
    for (PsiElement it : elements) {
      obj.addBefore(it, obj.getLastChild());
      obj.getNode().addLeaf(TokenType.WHITE_SPACE, "\n", obj.getNode().getLastChildNode());
    }

    CodeStyleManager.getInstance(project).reformatText(obj.getContainingFile(), List.of(obj.getTextRange()));
  }
}
