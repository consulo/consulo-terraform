// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.HclTypeModelKt;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementGenerator;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.HCLValue;
import org.jspecify.annotations.Nullable;

import java.util.List;

@ExtensionImpl
public class TfIncorrectVariableTypeInspection extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return UtilKt.isTfOrTofuPsiFile(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    PsiFile file = holder.getFile();
    if (!TfPsiPatterns.TerraformConfigFile.accepts(file)) {
      return PsiElementVisitor.EMPTY_VISITOR;
    }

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
      if (!TfPsiPatterns.VariableRootBlock.accepts(block)) return;

      HCLObject obj = block.getObject();
      if (obj == null) return;

      HCLProperty typeProperty = obj.findProperty(TfTypeModel.TypeProperty.getName());
      HCLExpression typePropertyValue = typeProperty != null ? typeProperty.getValue() : null;
      if (typePropertyValue == null) return;

      if (typePropertyValue instanceof HCLStringLiteral literal) {
        /*
        The legacy variable type hint form, using a quoted string, allows only the
        values "string", "list", and "map". To provide a full type expression, remove
        the surrounding quotes and give the type expression directly.
         */
        checkVariableTypeDefinitionLegacy(block, literal);
      }
      else {
        checkVariableTypeDefinition(block, typePropertyValue);
      }
    }

    @RequiredReadAction
    private void checkVariableTypeDefinitionLegacy(HCLBlock block, HCLStringLiteral typePropertyValue) {
      List<String> legacyAllowedValues = List.of("string", "list", "map");
      String expected = typePropertyValue.getValue();
      if (!legacyAllowedValues.contains(expected)) {
        holder.newProblem(HCLLocalize.incorrectVariableTypeInspectionLegacyVariableErrorMessage(UtilKt.joinCommaOr(legacyAllowedValues)))
          .range(typePropertyValue)
          .create();
      }

      HCLObject obj = block.getObject();
      HCLProperty defaultProperty = obj != null ? obj.findProperty(TfTypeModel.VariableDefault.getName()) : null;
      if (defaultProperty == null) return;

      if (!(defaultProperty.getValue() instanceof HCLValue value)) return;
      HclType actual = ExtensionsKt.getType(value);
      if (actual == null) return;

      if (actual.equals(Types.Null)) return; // Allowed in Terraform 0.12

      if ((expected.equals("string") && !Types.SimpleValueTypes.contains(actual))
          || (expected.equals("list") && !HclTypeModelKt.isListType(actual))
          || (expected.equals("map") && !HclTypeModelKt.isObjectType(actual))) {
        String to;
        if (Types.SimpleValueTypes.contains(actual)) {
          to = "string";
        }
        else if (HclTypeModelKt.isListType(actual)) {
          to = "list";
        }
        else if (HclTypeModelKt.isObjectType(actual)) {
          to = "map";
        }
        else {
          holder.newProblem(HCLLocalize.incorrectVariableTypeInspectionTypeMismatchErrorMessage(actual.getPresentableText(), expected))
            .range(value)
            .create();
          return;
        }
        holder.newProblem(HCLLocalize.incorrectVariableTypeInspectionTypeMismatchSimplifiedErrorMessage(expected))
          .range(value)
          .withFix(new ChangeVariableType(to))
          .create();
      }
    }

    @RequiredReadAction
    private void checkVariableTypeDefinition(HCLBlock block, HCLExpression value) {
      // next statement will also check type and add warnings if needed
      HclType expected = new TypeSpecificationValidator(holder, true).getType(value);
      if (expected == null) return;

      HCLObject obj = block.getObject();
      HCLProperty defaultProperty = obj != null ? obj.findProperty(TfTypeModel.VariableDefault.getName()) : null;
      if (defaultProperty == null || !(defaultProperty.getValue() instanceof HCLValue defaultValue)) return;
      HclType actual = ExtensionsKt.getType(defaultValue);
      if (actual == null) return;

      if (actual.equals(Types.Null)) return; // Allowed in Terraform 0.12

      if (!HclTypeModelKt.isConvertibleTo(actual, expected)) {
        holder.newProblem(HCLLocalize.incorrectVariableTypeInspectionTypeMismatchErrorMessage(actual.getPresentableText(),
                                                                                               expected.getPresentableText()))
          .range(defaultValue)
          .create();
      }
    }
  }

  private static final class ChangeVariableType implements LocalQuickFix {
    private final String toType;

    private ChangeVariableType(String toType) {
      this.toType = toType;
    }

    @Override
    public LocalizeValue getName() {
      return HCLLocalize.incorrectVariableTypeInspectionChangeTypeQuickFixName(toType);
    }

    @Override
    @RequiredReadAction
    public void applyFix(Project project, ProblemDescriptor descriptor) {
      PsiElement element = descriptor.getPsiElement();
      if (!(element instanceof HCLValue)) return;
      if (!(element.getParent() instanceof HCLProperty property)) return;
      if (!(property.getParent() instanceof HCLObject obj)) return;
      HCLProperty typeProperty = obj.findProperty(TfTypeModel.TypeProperty.getName());

      if (typeProperty == null) {
        obj.addAfter(new HCLElementGenerator(project).createProperty("type", "\"" + toType + "\""), obj.getFirstChild());
      }
      else {
        // Replace property value, though it may create errors in .tfvars
        HCLExpression typeValue = typeProperty.getValue();
        if (typeValue != null) {
          typeValue.replace(new HCLElementGenerator(project).createStringLiteral(toType));
        }
      }
    }
  }

  @Override
  public String getShortName() {
    return "TfIncorrectVariableType";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.incorrectVariableTypeInspectionDisplayName();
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
