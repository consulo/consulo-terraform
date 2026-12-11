// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.stack.component;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.HclTypeImpl;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.hcl.codeinsight.HclObjectKeyCompletionProvider;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class TfComponentObjectKeyCompletionProvider extends HclObjectKeyCompletionProvider {
  public static final TfComponentObjectKeyCompletionProvider INSTANCE = new TfComponentObjectKeyCompletionProvider();

  private TfComponentObjectKeyCompletionProvider() {
  }

  @Override
  @RequiredReadAction
  public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
    HCLObject hclObject = getParentHclObject(parameters);
    if (hclObject == null) return;
    if (!(hclObject.getParent() instanceof HCLProperty componentProperty)) return;
    HCLBlock componentBlock = PsiTreeUtil.getParentOfType(componentProperty, HCLBlock.class, true);
    if (componentBlock == null) return;

    Collection<PropertyType> properties;
    if (TfComponentPsiPatterns.InputsPropertyBlock.accepts(componentProperty)) {
      properties = TfModelHelper.getModuleRequiredVariables(componentBlock).values();
    }
    else if (TfComponentPsiPatterns.ProvidersPropertyOfComponent.accepts(componentProperty)) {
      Module module = Module.getAsModuleBlock(componentBlock);
      List<HCLProperty> providers = module != null ? module.getDefinedRequiredProviders() : null;
      if (providers == null) return;
      properties = mapProvidersToProperties(providers);
    }
    else {
      properties = null;
    }

    if (properties == null) return;
    for (PropertyType candidate : properties) {
      if (hclObject.findProperty(candidate.getName()) == null) {
        result.addElement(TfCompletionUtil.createPropertyOrBlockType(candidate));
      }
    }
  }

  private static List<PropertyType> mapProvidersToProperties(List<HCLProperty> providers) {
    List<PropertyType> result = new ArrayList<>(providers.size());
    for (HCLProperty provider : providers) {
      HCLProperty versionProperty = provider.getValue() instanceof HCLObject object ? object.findProperty(Constants.HCL_VERSION_IDENTIFIER) : null;
      HCLExpression versionValue = versionProperty != null ? versionProperty.getValue() : null;
      String version = versionValue != null ? StringUtil.unquoteString(versionValue.getText()) : "";

      result.add(new PropertyType(provider.getName(), new HclTypeImpl(version)));
    }
    return result;
  }
}
