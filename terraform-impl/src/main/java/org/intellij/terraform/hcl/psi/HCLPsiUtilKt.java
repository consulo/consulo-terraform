// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi;

import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.util.lang.Pair;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class HCLPsiUtilKt {
  private HCLPsiUtilKt() {
  }

  public static @Nullable Module getTerraformModule(BaseExpression element) {
    HCLElement host = ILExpressionBaseKt.getHCLHost(element);
    if (host == null) return null;
    return ExtensionsKt.getTerraformModule(host);
  }

  public static List<Variable> getLocalDefinedVariables(BaseExpression element) {
    Module module = getTerraformModule(element);
    return module != null ? module.getAllVariables() : List.of();
  }

  public static List<String> getDefinedLocalsInModule(BaseExpression element) {
    Module module = getTerraformModule(element);
    if (module == null) return List.of();
    List<String> result = new ArrayList<>();
    for (Pair<String, HCLProperty> local : module.getAllLocals()) {
      result.add(local.getFirst());
    }
    return result;
  }

  public static @Nullable HCLBlock getHclBlockForSelfContext(BaseExpression position) {
    HCLElement host = ILExpressionBaseKt.getHCLHost(position);
    if (host == null) return null;
    HCLBlock result = getProvisionerOfResource(host);
    if (result == null) result = getConnectionOfResource(host);
    if (result == null) result = getPostConditionOfBlock(host);
    return result;
  }

  public static @Nullable HCLBlock getProvisionerOfResource(HCLElement host) {
    HCLBlock provisioner = PsiTreeUtil.getParentOfType(host, HCLBlock.class, true);
    if (provisioner == null) return null;

    String type = UtilKt.getNameElementUnquoted(provisioner, 0);
    if (Constants.HCL_CONNECTION_IDENTIFIER.equals(type)) return getProvisionerOfResource(provisioner);
    if (Constants.HCL_PROVISIONER_IDENTIFIER.equals(type)) return getParentResourceBlock(provisioner);
    return null;
  }

  public static @Nullable HCLBlock getConnectionOfResource(HCLElement host) {
    HCLBlock connection = PsiTreeUtil.getParentOfType(host, HCLBlock.class, true);
    if (connection == null) return null;

    if (Constants.HCL_CONNECTION_IDENTIFIER.equals(UtilKt.getNameElementUnquoted(connection, 0))) {
      return getParentResourceBlock(connection);
    }
    return null;
  }

  public static @Nullable HCLBlock getPostConditionOfBlock(HCLElement host) {
    HCLBlock postCondition = PsiTreeUtil.getParentOfType(host, HCLBlock.class, true);
    if (postCondition == null) return null;
    if (!Objects.equals(UtilKt.getNameElementUnquoted(postCondition, 0), Constants.HCL_POSTCONDITION_BLOCK_IDENTIFIER)) {
      return null;
    }

    HCLBlock lifecycle = PsiTreeUtil.getParentOfType(postCondition, HCLBlock.class, true);
    if (lifecycle == null || !Objects.equals(UtilKt.getNameElementUnquoted(lifecycle, 0), Constants.HCL_LIFECYCLE_IDENTIFIER)) {
      return null;
    }

    HCLBlock resourceOrData = PsiTreeUtil.getParentOfType(lifecycle, HCLBlock.class, true);
    return TfPsiPatterns.ResourceRootBlock.accepts(resourceOrData) || TfPsiPatterns.DataSourceRootBlock.accepts(resourceOrData)
           ? resourceOrData
           : null;
  }

  public static @Nullable HCLBlock getParentResourceBlock(HCLElement element) {
    HCLBlock resource = PsiTreeUtil.getParentOfType(element, HCLBlock.class, true);
    return TfPsiPatterns.ResourceRootBlock.accepts(resource) ? resource : null;
  }

  public static @Nullable HCLBlock getResource(BaseExpression position) {
    HCLElement host = ILExpressionBaseKt.getHCLHost(position);
    if (host == null) return null;
    return getParentResourceBlock(host);
  }

  public static @Nullable HCLBlock getDataSource(BaseExpression position) {
    HCLElement host = ILExpressionBaseKt.getHCLHost(position);
    if (host == null) return null;
    HCLBlock dataSource = PsiTreeUtil.getParentOfType(host, HCLBlock.class, true);
    return TfPsiPatterns.DataSourceRootBlock.accepts(dataSource) ? dataSource : null;
  }

  public static @Nullable HCLBlock getContainingResourceOrDataSource(@Nullable HCLElement element) {
    if (element == null) return null;
    PsiElement result = PsiTreeUtil.findFirstParent(element, true, it ->
      TfPsiPatterns.DataSourceRootBlock.accepts(it) ||
      TfPsiPatterns.ResourceRootBlock.accepts(it)
    );
    return result instanceof HCLBlock block ? block : null;
  }

  public static @Nullable HCLBlock getContainingResourceOrDataSourceOrModule(@Nullable HCLElement element) {
    if (element == null) return null;
    PsiElement result = PsiTreeUtil.findFirstParent(element, true, it ->
      TfPsiPatterns.DataSourceRootBlock.accepts(it) ||
      TfPsiPatterns.ResourceRootBlock.accepts(it) ||
      TfPsiPatterns.ModuleRootBlock.accepts(it)
    );
    return result instanceof HCLBlock block ? block : null;
  }
}
