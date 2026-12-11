// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.psi;

import consulo.annotation.access.RequiredReadAction;
import consulo.document.util.TextRange;
import consulo.language.psi.ElementManipulators;
import consulo.language.psi.PsiElement;
import consulo.language.util.IncorrectOperationException;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.hil.psi.HCLElementLazyReferenceBase;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class DependsOnLazyReference extends HCLElementLazyReferenceBase<HCLStringLiteral> {
  public DependsOnLazyReference(HCLStringLiteral element) {
    super(element, false);
  }

  private static @Nullable PsiElement parent4(PsiElement element) {
    PsiElement p = element.getParent();
    for (int i = 0; i < 3 && p != null; i++) {
      p = p.getParent();
    }
    return p;
  }

  @Override
  @RequiredReadAction
  public List<PsiElement> resolve(boolean incompleteCode, boolean includeFake) {
    HCLStringLiteral element = getElement();
    if (!(parent4(element) instanceof HCLBlock block)) return Collections.emptyList();

    Module module = ExtensionsKt.getTerraformModule(element);
    if (incompleteCode) {
      Map<String, PsiElement> resources = new LinkedHashMap<>();
      for (HCLBlock it : module.getDefinedResources()) {
        resources.put(UtilKt.getNameElementUnquoted(it, 1) + "." + it.getName(), it);
      }
      Map<String, PsiElement> data = new LinkedHashMap<>();
      for (HCLBlock it : module.getDefinedDataSources()) {
        data.put("data." + UtilKt.getNameElementUnquoted(it, 1) + "." + it.getName(), it);
      }
      Map<String, PsiElement> modules = new LinkedHashMap<>();
      for (HCLBlock it : module.getDefinedModules()) {
        modules.put("module." + it.getName(), it);
      }
      Map<String, PsiElement> variables = new LinkedHashMap<>();
      for (Variable variable : module.getAllVariables()) {
        HCLBlock it = variable.getDeclaration();
        variables.put("var." + it.getName(), it);
      }

      String type = UtilKt.getNameElementUnquoted(block, 0);
      if ("data".equals(type)) {
        data.remove("data." + UtilKt.getNameElementUnquoted(block, 1) + "." + block.getName());
      }
      else if ("resource".equals(type)) {
        resources.remove(UtilKt.getNameElementUnquoted(block, 1) + "." + block.getName());
      }
      else if ("module".equals(type)) {
        modules.remove("module." + block.getName());
      }
      else if ("variable".equals(type)) {
        variables.remove("var." + block.getName());
      }

      List<PsiElement> result = new ArrayList<>(resources.values());
      result.addAll(data.values());
      result.addAll(modules.values());
      result.addAll(variables.values());
      return result;
    }
    else {
      String[] split = element.getValue().split("\\.", -1);
      if (split.length == 2) {
        switch (split[0]) {
          case "var": {
            List<PsiElement> result = new ArrayList<>();
            for (Variable variable : module.findVariables(split[1])) {
              result.add(variable.getDeclaration());
            }
            return result;
          }
          case "module":
            return new ArrayList<>(module.getDefinedModules(split[1]));
          default:
            return new ArrayList<>(module.getDefinedResources(split[0], split[1]));
        }
      }
      else if (split.length == 3) {
        switch (split[0]) {
          case "data":
            return new ArrayList<>(module.getDefinedDataSources(split[1], split[2]));
          case "module": {
            List<PsiElement> result = new ArrayList<>();
            for (HCLBlock moduleBlock : module.getDefinedModules(split[1])) {
              Module asModule = Module.getAsModuleBlock(moduleBlock);
              if (asModule == null) continue;
              for (HCLBlock output : asModule.getDefinedOutputs()) {
                if (Objects.equals(output.getName(), split[2])) {
                  result.add(output);
                }
              }
            }
            return result;
          }
          default:
            break;
        }
      }
    }
    return Collections.emptyList();
  }

  @RequiredReadAction
  private TextRange getRangeInElementForRename() {
    HCLStringLiteral element = getElement();
    if (!(parent4(element) instanceof HCLBlock)) return getRangeInElement();
    String value = element.getValue();
    String[] split = value.split("\\.", -1);
    if ((split.length == 3 && split[0].equals("data")) || split.length == 2) {
      int ll = split[split.length - 1].length();
      int tl = element.getTextLength();
      return TextRange.create(tl - 1 - ll, tl - 1);
    }
    return getRangeInElement();
  }

  @Override
  @RequiredReadAction
  public PsiElement handleElementRename(String newElementName) throws IncorrectOperationException {
    HCLStringLiteral element = getElement();
    return ElementManipulators.getNotNullManipulator(element).handleContentChange(element, getRangeInElementForRename(), newElementName);
  }
}
