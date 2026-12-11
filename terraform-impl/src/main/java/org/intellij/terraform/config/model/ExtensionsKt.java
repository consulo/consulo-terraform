// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.scope.GlobalSearchScopesCore;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.light.LightVirtualFileBase;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.*;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hil.psi.ILExpression;
import org.intellij.terraform.hil.psi.TypeCachedValueProvider;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.jspecify.annotations.Nullable;
import java.util.Objects;

public final class ExtensionsKt {
  private ExtensionsKt() {
  }

  public static Module getTerraformModule(HCLElement receiver) {
    PsiFile file = Objects.requireNonNull(receiver.getContainingFile()).getOriginalFile();
    assert file instanceof HCLFile;
    return Module.getModule(file);
  }

  public static GlobalSearchScope getTerraformSearchScope(PsiElement receiver) {
    PsiFile file = Objects.requireNonNull(receiver.getContainingFile()).getOriginalFile();
    PsiDirectory directory = file.getContainingDirectory();
    if (directory == null) {
      if (receiver instanceof ILExpression) {
        PsiFile topLevelFile = InjectedLanguageManager.getInstance(receiver.getProject()).getTopLevelFile(receiver);
        directory = topLevelFile != null ? topLevelFile.getContainingDirectory() : null;
      }
    }
    if (directory == null) {
      // File only in-memory, assume as only file in module
      VirtualFile vf = originalFileOrSelf(file.getVirtualFile());
      VirtualFile parent = vf != null ? vf.getParent() : null;
      if (parent == null) return GlobalSearchScope.fileScope(file);
      return GlobalSearchScopesCore.directoryScope(file.getProject(), parent, false);
    }
    else {
      return GlobalSearchScopesCore.directoryScope(directory, false);
    }
  }

  private static @Nullable VirtualFile originalFileOrSelf(@Nullable VirtualFile file) {
    if (file instanceof LightVirtualFileBase lightFile) {
      VirtualFile original = lightFile.getOriginalFile();
      if (original != null) return original;
    }
    return file;
  }

  public static @Nullable String identifierOrLiteralText(@Nullable HCLElement receiver) {
    if (receiver instanceof HCLIdentifier identifier) return identifier.getId();
    if (receiver instanceof HCLStringLiteral literal) return literal.getValue();
    return null;
  }

  public static @Nullable String getProviderFQName(HCLBlock receiver) {
    String provider = UtilKt.getNameElementUnquoted(receiver, 1);
    if (provider == null) return null;
    HCLObject object = receiver.getObject();
    HCLProperty aliasProperty = object != null ? object.findProperty("alias") : null;
    String alias = identifierOrLiteralText(aliasProperty != null ? aliasProperty.getValue() : null);
    return alias != null ? provider + "." + alias : provider;
  }

  public static @Nullable String toAliasProviderName(HCLExpression receiver) {
    if (!(receiver instanceof HCLSelectExpression select)) return null;
    String fromName = identifierOrLiteralText(select.getFrom());
    if (fromName == null) return null;
    String fieldName = identifierOrLiteralText(select.getField());
    if (fieldName == null) return null;
    return fromName + "." + fieldName;
  }

  public static @Nullable HclType getType(@Nullable BaseExpression receiver) {
    if (receiver == null) return null;
    return TypeCachedValueProvider.getType(receiver);
  }

  public static boolean isInTerraformFile(BaseExpression receiver) {
    HCLElement host = ILExpressionBaseKt.getHCLHost(receiver);
    return TfPsiPatterns.TerraformFile.accepts(host != null ? host.getContainingFile() : null);
  }

  public static String ensureHavePrefix(String receiver, String prefix) {
    return receiver.startsWith(prefix) ? receiver : (prefix + receiver);
  }

  // JSON helpers (Gson)

  public static boolean isNotEmpty(JsonObject receiver) {
    return receiver.size() > 0;
  }

  public static @Nullable JsonObject obj(JsonObject receiver, String name) {
    JsonElement element = receiver.get(name);
    return element instanceof JsonObject jsonObject ? jsonObject : null;
  }

  public static @Nullable JsonArray array(JsonObject receiver, String name) {
    JsonElement element = receiver.get(name);
    return element instanceof JsonArray jsonArray ? jsonArray : null;
  }

  public static @Nullable String string(JsonObject receiver, String name) {
    return stringValue(receiver.get(name));
  }

  public static @Nullable Number number(JsonObject receiver, String name) {
    JsonElement node = receiver.get(name);
    if (!(node instanceof JsonPrimitive primitive) || !primitive.isNumber()) return null;
    return primitive.getAsNumber();
  }

  /**
   * {@code ObjectNode.boolean(name)}; renamed, since {@code boolean} is a Java keyword.
   */
  public static @Nullable Boolean bool(JsonObject receiver, String name) {
    JsonElement node = receiver.get(name);
    if (!(node instanceof JsonPrimitive primitive) || !primitive.isBoolean()) return null;
    return primitive.getAsBoolean();
  }

  /**
   * Returns the string value of a JSON string node, otherwise null (equivalent of {@code JsonNode.stringValue(null)}).
   */
  public static @Nullable String stringValue(@Nullable JsonElement node) {
    if (!(node instanceof JsonPrimitive primitive) || !primitive.isString()) return null;
    return primitive.getAsString();
  }
}
