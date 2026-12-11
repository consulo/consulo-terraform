// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.actions.TfInitActionKt;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.jspecify.annotations.Nullable;

import java.util.Map;

@ExtensionImpl
public class TfUnknownPropertyInspection extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return UtilKt.isTfOrTofuPsiFile(file) && TfInitActionKt.isInitializedDir(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return new TfPropertyVisitor(holder);
  }

  public static class TfPropertyVisitor extends HCLElementVisitor {
    private final ProblemsHolder holder;

    public TfPropertyVisitor(ProblemsHolder holder) {
      this.holder = holder;
    }

    public ProblemsHolder getHolder() {
      return holder;
    }

    @Override
    @RequiredReadAction
    public void visitProperty(HCLProperty property) {
      super.visitProperty(property);

      HCLBlock hclBlock = getBlockOfProperty(property);
      if (hclBlock == null) return;
      Map<String, PropertyOrBlockType> properties = TfModelHelper.getBlockProperties(hclBlock);
      if (properties.isEmpty()) return;

      String propertyName = property.getName();
      if (!properties.containsKey(propertyName)) {
        holder.newProblem(HCLLocalize.unknownPropertyInBlockInspectionErrorMessage(propertyName))
          .range(property)
          .withOptionalFix(TfInitActionKt.createQuickFixNotInitialized(property))
          .withFix(new RemovePropertyQuickFix(property))
          .create();
      }
    }

    private static @Nullable HCLBlock getBlockOfProperty(HCLElement element) {
      HCLObject hclObject = element.getParent() instanceof HCLObject obj ? obj : null;
      HCLBlock hclBlock = hclObject != null && hclObject.getParent() instanceof HCLBlock block ? block : null;
      return TfPsiPatterns.RootBlock.accepts(hclBlock) ? hclBlock : null;
    }
  }

  private static final class RemovePropertyQuickFix extends RemovePsiElementQuickFix {
    RemovePropertyQuickFix(HCLElement element) {
      super(element);
    }

    @Override
    public LocalizeValue getText() {
      return HCLLocalize.unknownPropertyInBlockInspectionQuickFixName();
    }
  }

  @Override
  public String getShortName() {
    return "TfUnknownProperty";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.unknownPropertyInBlockInspectionDisplayName();
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HCLLocalize.terraformFilesInspectionGroupDisplayName();
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.WARNING;
  }

  @Override
  public @Nullable Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
