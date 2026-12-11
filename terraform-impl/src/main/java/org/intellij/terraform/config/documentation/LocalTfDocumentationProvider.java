// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.documentation;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.terraform.localize.HCLLocalize;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.BaseModelType;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.config.psi.TfDocumentPsi;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLValue;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.hcl.psi.common.LiteralExpression;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

public final class LocalTfDocumentationProvider {
  private LocalTfDocumentationProvider() {
  }

  @RequiredReadAction
  public static @Nullable String fetchLocalDescription(@Nullable PsiElement element) {
    if (element instanceof HCLProperty property) {
      return provideDocForProperty(property);
    }
    else if (element instanceof HCLBlock block) {
      return provideDocForHclBlock(block);
    } //Block parameters
    else if (element instanceof HCLIdentifier identifier) {
      return provideDocForIdentifier(identifier);
    } //Workaround for documentation - we do not parse type identifier in top-level blocks
    else if (element instanceof TfDocumentPsi documentPsi) {
      HCLBlock block = HCLDocumentationUtilsKt.getBlockForDocumentationLink(documentPsi, documentPsi.getName());
      return block != null ? provideDocForHclBlock(block) : null;
    }
    return null;
  }

  @RequiredReadAction
  private static @Nullable String provideDocForProperty(HCLProperty element) {
    HCLBlock block = PsiTreeUtil.getParentOfType(element, HCLBlock.class, true);
    if (block == null) return null;
    PropertyOrBlockType propertyOrBlock = TfModelHelper.getBlockProperties(block).get(element.getName());
    if (propertyOrBlock instanceof PropertyType property) {
      String description = property.getDescription();
      return HCLLocalize.terraformDocProperty01Br2(element.getName(), property.getType().getPresentableText(),
                                                   description != null ? description : "").get();
    }
    else if (TfPsiPatterns.LocalsRootBlock.accepts(block)) {
      return HCLLocalize.terraformDocLocalValue0(element.getName()).get();
    }
    return null;
  }

  @RequiredReadAction
  private static @Nullable String provideDocForHclBlock(HCLBlock element) {
    if (TfPsiPatterns.VariableRootBlock.accepts(element)) return getVariableDocumentation(element);
    if (TfPsiPatterns.OutputRootBlock.accepts(element)) return getOutputBlockDocumentation(element);
    if (TfPsiPatterns.ResourceRootBlock.accepts(element)) return getTypedBlockDocumentation(element, Constants.HCL_RESOURCE_IDENTIFIER);
    if (TfPsiPatterns.DataSourceRootBlock.accepts(element)) return getTypedBlockDocumentation(element, Constants.HCL_DATASOURCE_IDENTIFIER);
    if (TfPsiPatterns.ProviderRootBlock.accepts(element)) return getTypedBlockDocumentation(element, Constants.HCL_PROVIDER_IDENTIFIER);
    return HCLDocumentationUtilsKt.calculateBlockDescription(element);
  }

  @RequiredReadAction
  private static String getVariableDocumentation(HCLBlock element) {
    Variable variable = new Variable(element);
    String typeExpression = variable.getTypeExpression() instanceof LiteralExpression literal ? " of type " + literal.getUnquotedText() : "";
    String description = variable.getDescription() instanceof LiteralExpression literal ? "<br/> " + literal.getUnquotedText() : "";
    HCLExpression defaultExpression = variable.getDefault();
    String defaultValue = defaultExpression instanceof HCLValue value ? "<br/>Default value: " + value.getText() : "";
    return HCLLocalize.terraformDocVariable0123(variable.getName(), typeExpression, description, defaultValue).get();
  }

  // "terraform.doc.hcl.output.0.of.type.1"
  @RequiredReadAction
  private static String getOutputBlockDocumentation(HCLBlock element) {
    HCLProperty descriptionProperty = null;
    HCLObject obj = element.getObject();
    if (obj != null) {
      for (PsiElement child : obj.getChildren()) {
        if (TfPsiPatterns.DescriptionProperty.accepts(child)) {
          descriptionProperty = child instanceof HCLProperty property ? property : null;
          break;
        }
      }
    }

    HCLExpression descriptionValue = descriptionProperty != null ? descriptionProperty.getValue() : null;
    String description = descriptionValue != null ? StringUtil.unquoteString(descriptionValue.getText()) : null;
    return HCLLocalize.terraformDocHclOutput0OfType1(String.valueOf(UtilKt.getNameElementUnquoted(element, 1)), description != null ? description : "").get();
  }

  // "terraform.doc.hcl.resource.0.of.type.1", "terraform.doc.hcl.datasource.0.of.type.1", "terraform.doc.hcl.provider.0.of.type.1"
  @RequiredReadAction
  private static @Nullable String getTypedBlockDocumentation(HCLBlock element, String kind) {
    String blockType = UtilKt.getNameElementUnquoted(element, 0);
    if (blockType == null) return null;
    if (TfTypeModel.findRootBlock(blockType, element) == null) return null;

    String resourceType = blockType.toLowerCase(Locale.ROOT);
    String identifier = UtilKt.getNameElementUnquoted(element, 1);
    if (identifier == null) return null;

    TfTypeModel model = TypeModelProvider.getModel(element);
    BlockType type = switch (resourceType) {
      case Constants.HCL_RESOURCE_IDENTIFIER -> model.getResourceType(identifier, element);
      case Constants.HCL_DATASOURCE_IDENTIFIER -> model.getDataSourceType(identifier, element);
      case Constants.HCL_PROVIDER_IDENTIFIER -> model.getProviderType(identifier, element);
      default -> null;
    };
    String description = type != null ? type.getDescription() : null;
    String descriptionText = description != null ? description : "";

    return switch (kind) {
      case Constants.HCL_RESOURCE_IDENTIFIER ->
        HCLLocalize.terraformDocHclResource0OfType1(element.getName(), identifier, descriptionText).get();
      case Constants.HCL_DATASOURCE_IDENTIFIER ->
        HCLLocalize.terraformDocHclDatasource0OfType1(element.getName(), identifier, descriptionText).get();
      // the message has two placeholders only, the third argument of the original call is never shown
      default -> HCLLocalize.terraformDocHclProvider0OfType1(element.getName(), identifier).get();
    };
  }

  @RequiredReadAction
  private static @Nullable String provideDocForIdentifier(HCLIdentifier element) {
    HCLBlock parentBlock = HCLDocumentationUtilsKt.getBlockForHclIdentifier(element);
    if (parentBlock == null) return null;
    String parentBlockType = UtilKt.getNameElementUnquoted(parentBlock, 1);
    if (parentBlockType == null) {
      parentBlockType = UtilKt.getNameElementUnquoted(parentBlock, 0);
    }
    if (!(TfModelHelper.getBlockProperties(parentBlock).get(element.getId()) instanceof BaseModelType property)) return null;
    String description = property.getDescription() != null ? property.getDescription() : "";
    return HCLLocalize.terraformDocArgument01Br2(String.valueOf(parentBlockType), element.getId(), description).get();
  }

}
