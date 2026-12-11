// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.navigation.HCLQualifiedNameProvider;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// TODO: Support overrides in separate files
@ExtensionImpl
public class HclDuplicatedPropertyInspection extends TfDuplicatedInspectionBase {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return UtilKt.isHclCompatiblePsiFile(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return createVisitor(holder);
  }

  @Override
  public PsiElementVisitor createVisitor(ProblemsHolder holder) {
    return new MyEV(holder);
  }

  public class MyEV extends HCLElementVisitor {
    private final ProblemsHolder holder;

    public MyEV(ProblemsHolder holder) {
      this.holder = holder;
    }

    public ProblemsHolder getHolder() {
      return holder;
    }

    @Override
    @RequiredReadAction
    public void visitBlock(HCLBlock block) {
      // TODO: Check whether it's correct to check FQN
      if (HCLQualifiedNameProvider.getFQN(block) == null) return;
      // TODO: Support sub-blocks (based on model)
      HCLObject obj = block.getObject();
      if (obj == null) return;
      List<HCLProperty> properties = obj.getPropertyList();
      Map<String, PropertyOrBlockType> model = TfModelHelper.getBlockProperties(block);
      Map<String, List<HCLProperty>> grouped = new LinkedHashMap<>();
      for (HCLProperty property : properties) {
        grouped.computeIfAbsent(property.getName(), k -> new ArrayList<>()).add(property);
      }
      for (Map.Entry<String, List<HCLProperty>> entry : grouped.entrySet()) {
        String name = entry.getKey();
        List<HCLProperty> props = entry.getValue();
        if (props.size() < 2) continue;
        if (!(model.get(name) instanceof PropertyType)) continue;
        for (HCLProperty prop : props) {
          holder.newProblem(HCLLocalize.duplicatedBlockPropertyInspectionDuplicatePropertyErrorMessage(name))
            .range(prop.getNameElement())
            .highlightType(ProblemHighlightType.GENERIC_ERROR)
            .withFixes(getDefaultFixes(prop, props))
            .create();
        }
      }
    }
  }

  @Override
  public String getShortName() {
    return "HclDuplicatedProperty";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.duplicatedBlockPropertyInspectionDisplayName();
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HCLLocalize.hclFilesInspectionGroupDisplayName();
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.ERROR;
  }

  @Override
  public @Nullable Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
