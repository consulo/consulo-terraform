// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import consulo.application.util.CachedValuesManager;
import consulo.language.psi.PsiElement;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public class Variable extends Block {
  private final HCLBlock declaration;
  private volatile @Nullable String name;

  public Variable(HCLBlock declaration) {
    super(TfTypeModel.Variable);
    this.declaration = declaration;
  }

  public HCLBlock getDeclaration() {
    return declaration;
  }

  public String getName() {
    String result = name;
    if (result == null) {
      result = declaration.getName();
      name = result;
    }
    return result;
  }

  public PsiElement getNameIdentifier() {
    return Objects.requireNonNull(declaration.getNameIdentifier());
  }

  private @Nullable HCLExpression findPropertyValue(String propertyName) {
    HCLObject object = declaration.getObject();
    if (object == null) return null;
    HCLProperty property = object.findProperty(propertyName);
    return property != null ? property.getValue() : null;
  }

  public @Nullable HCLExpression getDefault() {
    return findPropertyValue(TfTypeModel.VariableDefault.getName());
  }

  public @Nullable HCLExpression getTypeExpression() {
    return findPropertyValue(TfTypeModel.TypeProperty.getName());
  }

  public @Nullable HclType getType() {
    HCLExpression expression = getTypeExpression();
    if (expression == null) return null;
    return CachedValuesManager.getManager(declaration.getProject()).getCachedValue(expression, new VariableTypeCachedValueProvider(expression));
  }

  public @Nullable HclType getCombinedType() {
    HclType typeType = getType();
    HclType defType = ExtensionsKt.getType(getDefault());
    if (defType == null) return typeType;
    if (typeType == null) return defType;
    return HclTypeModelKt.getCommonSupertype(List.of(defType, typeType));
  }

  public @Nullable HCLExpression getDescription() {
    return findPropertyValue(TfTypeModel.DescriptionProperty.getName());
  }

  @Override
  public boolean equals(@Nullable Object other) {
    if (!(other instanceof Variable)) return false;
    return declaration.equals(((Variable)other).declaration);
  }

  @Override
  public int hashCode() {
    return declaration.hashCode();
  }
}
