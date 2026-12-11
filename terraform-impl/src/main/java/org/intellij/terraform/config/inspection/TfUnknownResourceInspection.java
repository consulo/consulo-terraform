// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.progress.ProgressIndicatorProvider;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.actions.AddProviderAction;
import org.intellij.terraform.config.actions.TfInitActionKt;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.ProviderType;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;

import static org.intellij.terraform.config.Constants.HCL_DATASOURCE_IDENTIFIER;
import static org.intellij.terraform.config.Constants.HCL_PROVIDER_IDENTIFIER;
import static org.intellij.terraform.config.Constants.HCL_RESOURCE_IDENTIFIER;

@ExtensionImpl
public class TfUnknownResourceInspection extends LocalInspectionTool {

  private final List<String> allowedIdentifiers = List.of(HCL_RESOURCE_IDENTIFIER, HCL_DATASOURCE_IDENTIFIER, HCL_PROVIDER_IDENTIFIER);

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return org.intellij.terraform.UtilKt.isTfOrTofuPsiFile(file);
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return new TfBlockVisitor(holder);
  }

  public class TfBlockVisitor extends HCLElementVisitor {
    private final ProblemsHolder holder;

    public TfBlockVisitor(ProblemsHolder holder) {
      this.holder = holder;
    }

    public ProblemsHolder getHolder() {
      return holder;
    }

    @Override
    @RequiredReadAction
    public void visitBlock(HCLBlock block) {
      ProgressIndicatorProvider.checkCanceled();
      String blockTypeString = getBlockTypeString(block, allowedIdentifiers);
      if (blockTypeString == null) return;
      String identifier = UtilKt.getNameElementUnquoted(block, 1);
      if (identifier == null) return;

      TfTypeModel model = TypeModelProvider.getModel(block);
      ProviderType provider = model.getProviderType(identifier, block);
      if (provider == null) {
        holder.newProblem(HCLLocalize.unknownResourceIdentifierInspectionErrorMessage(blockTypeString, identifier))
          .range(block)
          .withOptionalFix(TfInitActionKt.createQuickFixNotInitialized(block))
          .withFix(new AddProviderAction(block))
          .create();
      }
      else if (getTypeForBlock(blockTypeString, identifier, block, model) == null) {
        holder.newProblem(HCLLocalize.unknownResourceIdentifierForKnownProvider(blockTypeString, identifier, provider.getFullName()))
          .range(block)
          .withOptionalFix(TfInitActionKt.createQuickFixNotInitialized(block))
          .create();
      }
    }
  }

  private static @Nullable BlockType getTypeForBlock(String blockType, String identifier, HCLBlock block, TfTypeModel model) {
    return switch (blockType) {
      case HCL_RESOURCE_IDENTIFIER -> model.getResourceType(identifier, block);
      case HCL_DATASOURCE_IDENTIFIER -> model.getDataSourceType(identifier, block);
      case HCL_PROVIDER_IDENTIFIER -> model.getProviderType(identifier, block);
      default -> null;
    };
  }

  private static @Nullable String getBlockTypeString(HCLBlock block, List<String> allowedIdentifiers) {
    String name = UtilKt.getNameElementUnquoted(block, 0);
    if (name == null) return null;
    String lowercase = name.toLowerCase(Locale.ROOT);
    return allowedIdentifiers.contains(lowercase) ? lowercase : null;
  }

  @Override
  public String getShortName() {
    return "TfUnknownResource";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.unknownResourceIdentifierInspectionDisplayName();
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
