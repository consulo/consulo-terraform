// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.document.util.TextRange;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.inject.InjectedLanguagePlaces;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLHeredocContent;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.common.MethodCallExpression;
import org.intellij.terraform.hil.ILLanguageInjector;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static org.intellij.terraform.config.patterns.TfPsiPatterns.DependsOnPattern;
import static org.intellij.terraform.config.patterns.TfPsiPatterns.HeredocInVariableExceptValidation;
import static org.intellij.terraform.config.patterns.TfPsiPatterns.StringLiteralInVariableExceptValidation;
import static org.intellij.terraform.config.patterns.TfPsiPatterns.TerraformRootBlock;

@ExtensionImpl
public class TfNoInterpolationsAllowedInspection extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return UtilKt.isTerraformFile(file) && TfPsiPatterns.TerraformConfigFile.accepts(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return new MyEV(holder);
  }

  public static class MyEV extends HCLElementVisitor {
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
      if (TerraformRootBlock.accepts(block)) {
        checkTerraform(block);
      }
    }

    @Override
    @RequiredReadAction
    public void visitStringLiteral(HCLStringLiteral o) {
      if (StringLiteralInVariableExceptValidation.accepts(o)) {
        reportRanges(o, "Variable block");
      }
    }

    @Override
    @RequiredReadAction
    public void visitHeredocContent(HCLHeredocContent o) {
      if (HeredocInVariableExceptValidation.accepts(o)) {
        checkHeredocInterpolationsInVariable(o);
      }
    }

    @Override
    @RequiredReadAction
    public void visitProperty(HCLProperty o) {
      if (DependsOnPattern.accepts(o)) {
        checkDependsOn(o);
      }
    }

    @RequiredReadAction
    private void checkTerraform(HCLBlock block) {
      // Ensure there's no interpolation in all string properties
      HCLObject obj = block.getObject();
      if (obj == null) return;
      for (HCLProperty property : obj.getPropertyList()) {
        if (property.getValue() instanceof HCLStringLiteral literal) {
          reportRanges(literal, "properties inside 'terraform' block");
        }
      }
    }

    @RequiredReadAction
    private void checkHeredocInterpolationsInVariable(HCLHeredocContent o) {
      List<TextRange> ranges = new ArrayList<>();
      ILLanguageInjector.getHCLHeredocContentInjections(o, getInjectedLanguagePlacesCollector(ranges));
      for (TextRange range : ranges) {
        holder.newProblem(HCLLocalize.illegalInterpolationsInspectionInVariableHeredoc())
          .range(o, range)
          .highlightType(ProblemHighlightType.ERROR)
          .create();
      }
    }

    @RequiredReadAction
    private void checkDependsOn(HCLProperty o) {
      if (!(o.getValue() instanceof HCLArray value)) return;
      List<HCLExpression> list = value.getElements();
      for (HCLExpression e : list) {
        if (e instanceof HCLStringLiteral literal) {
          reportRanges(literal, "depends_on");
        }
        else if (e instanceof MethodCallExpression<?>) {
          holder.newProblem(HCLLocalize.illegalInterpolationsInspectionNoFunctionCallsErrorMessage())
            .range(e)
            .highlightType(ProblemHighlightType.ERROR)
            .create();
        }
      }
    }

    @RequiredReadAction
    private void reportRanges(HCLStringLiteral e, String where) {
      List<TextRange> ranges = new ArrayList<>();
      ILLanguageInjector.getStringLiteralInjections(e, getInjectedLanguagePlacesCollector(ranges));
      for (TextRange range : ranges) {
        holder.newProblem(HCLLocalize.illegalInterpolationsInspectionDependsOnErrorMessage(where))
          .range(e, range)
          .highlightType(ProblemHighlightType.ERROR)
          .create();
      }
    }

    private static InjectedLanguagePlaces getInjectedLanguagePlacesCollector(List<TextRange> ranges) {
      return (language, rangeInsideHost, prefix, suffix) -> ranges.add(rangeInsideHost);
    }
  }

  @Override
  public String getShortName() {
    return "TfNoInterpolationsAllowed";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.illegalInterpolationsInspectionDisplayName();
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
    return HighlightDisplayLevel.ERROR;
  }

  @Override
  public @Nullable Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}
