// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.documentation;

import consulo.annotation.access.RequiredReadAction;
import consulo.application.ReadAction;
import consulo.language.psi.PsiElement;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.util.lang.Pair;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.documentation.psi.HclFakeElementPsiFactoryKt;
import org.intellij.terraform.config.model.ProviderType;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.config.psi.TfDocumentPsi;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.hcl.psi.common.ProviderDefinedFunction;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public abstract class BaseTfDocUrlProvider {

  public static final String RESOURCES = "resources";

  public static final String DATASOURCES = "data-sources";

  public static final String PROVIDER = "provider";

  public static final String FUNCTION = "functions";

  /**
   * Computes the documentation url synchronously; takes the read lock itself.
   */
  public List<@Nullable String> getDocumentationUrl(SmartPsiElementPointer<PsiElement> pointer) {
    BlockData blockData = buildBlockData(pointer);
    String type = blockData.getType();
    if (Constants.HCL_RESOURCE_IDENTIFIER.equals(type)) return Collections.singletonList(getDocUrl(blockData, RESOURCES));
    if (Constants.HCL_DATASOURCE_IDENTIFIER.equals(type)) return Collections.singletonList(getDocUrl(blockData, DATASOURCES));
    if (Constants.HCL_PROVIDER_IDENTIFIER.equals(type)) return Collections.singletonList(getDocUrl(blockData, PROVIDER));
    if (FUNCTION.equals(type)) return Collections.singletonList(getDocUrl(blockData, FUNCTION));
    return List.of();
  }

  protected abstract @Nullable String getDocUrl(BlockData blockData, String context);

  protected static final class BlockData {
    private final @Nullable String identifier;
    private final @Nullable String type;
    private final @Nullable String parameter;
    private final @Nullable ProviderData provider;

    public BlockData(@Nullable String identifier, @Nullable String type, @Nullable String parameter, @Nullable ProviderData provider) {
      this.identifier = identifier;
      this.type = type;
      this.parameter = parameter;
      this.provider = provider;
    }

    public @Nullable String getIdentifier() {
      return identifier;
    }

    public @Nullable String getType() {
      return type;
    }

    public @Nullable String getParameter() {
      return parameter;
    }

    public @Nullable ProviderData getProvider() {
      return provider;
    }

    @Override
    public boolean equals(Object o) {
      if (this == o) return true;
      if (!(o instanceof BlockData that)) return false;
      return Objects.equals(identifier, that.identifier) && Objects.equals(type, that.type) &&
             Objects.equals(parameter, that.parameter) && Objects.equals(provider, that.provider);
    }

    @Override
    public int hashCode() {
      return Objects.hash(identifier, type, parameter, provider);
    }

    @Override
    public String toString() {
      return "BlockData(identifier=" + identifier + ", type=" + type + ", parameter=" + parameter + ", provider=" + provider + ")";
    }
  }

  protected static final class ProviderData {
    private final String org;
    private final String provider;
    private final String version;

    public ProviderData(String org, String provider, String version) {
      this.org = org;
      this.provider = provider;
      this.version = version;
    }

    public String getOrg() {
      return org;
    }

    public String getProvider() {
      return provider;
    }

    public String getVersion() {
      return version;
    }

    @Override
    public boolean equals(Object o) {
      if (this == o) return true;
      if (!(o instanceof ProviderData that)) return false;
      return org.equals(that.org) && provider.equals(that.provider) && version.equals(that.version);
    }

    @Override
    public int hashCode() {
      return Objects.hash(org, provider, version);
    }

    @Override
    public String toString() {
      return "ProviderData(org=" + org + ", provider=" + provider + ", version=" + version + ")";
    }
  }

  private BlockData buildBlockData(SmartPsiElementPointer<PsiElement> pointer) {
    return ReadAction.compute(() -> {
      PsiElement element = pointer.getElement();
      if (element == null) return new BlockData("", "", null, null);
      // These HCL elements are not related with root HCLBlock, that's why we return BlockData directly
      BlockData providerFunctionData = getBlockDataIfProviderFunction(element);
      if (providerFunctionData != null) return providerFunctionData;
      BlockData requiredProviderData = getBlockDataIfRequiredProvider(element);
      if (requiredProviderData != null) return requiredProviderData;

      Pair<HCLBlock, @Nullable String> blockInfo;
      if (element instanceof HCLBlock hclBlock) {
        blockInfo = Pair.create(hclBlock, null);
      }
      else if (element instanceof HCLProperty property) {
        HCLIdentifier identifier = null;
        for (PsiElement child = property.getFirstChild(); child != null; child = child.getNextSibling()) {
          if (child instanceof HCLIdentifier hclIdentifier) {
            identifier = hclIdentifier;
            break;
          }
        }
        blockInfo = getBlockInfoForIdentifier(identifier);
      }
      else if (element instanceof HCLIdentifier identifier) {
        blockInfo = getBlockInfoForIdentifier(identifier);
      }
      else if (element instanceof TfDocumentPsi documentPsi) {
        HCLBlock relevantBlock = HCLDocumentationUtilsKt.getBlockForDocumentationLink(documentPsi, documentPsi.getName());
        blockInfo = relevantBlock != null ? Pair.create(relevantBlock, null) : null;
      }
      else {
        blockInfo = null;
      }
      HCLBlock block = blockInfo != null ? blockInfo.getFirst() : null;
      String parameter = blockInfo != null ? blockInfo.getSecond() : null;
      String type = block != null ? Objects.requireNonNullElse(UtilKt.getNameElementUnquoted(block, 0), "") : "";
      String identifier = block != null ? Objects.requireNonNullElse(UtilKt.getNameElementUnquoted(block, 1), "") : "";
      ProviderData providerData = getProviderData(element, identifier);
      return new BlockData(identifier, type, parameter, providerData);
    });
  }

  @RequiredReadAction
  private static @Nullable Pair<HCLBlock, @Nullable String> getBlockInfoForIdentifier(@Nullable HCLIdentifier hclIdentifier) {
    if (hclIdentifier == null) return null;
    HCLBlock parentBlock = HCLDocumentationUtilsKt.getBlockForHclIdentifier(hclIdentifier);
    String paramName = hclIdentifier.getId();
    return parentBlock != null ? Pair.create(parentBlock, paramName) : null;
  }

  @RequiredReadAction
  private static @Nullable ProviderData getProviderData(PsiElement element, String identifier) {
    ProviderType provider = getProvider(identifier, element);
    if (provider == null) return null;
    String version = provider.getVersion().isEmpty() ? Constants.LATEST_VERSION : provider.getVersion();
    return new ProviderData(provider.getNamespace(), provider.getType(), version);
  }

  @RequiredReadAction
  private static @Nullable ProviderType getProvider(String identifier, PsiElement element) {
    ProviderType fakeProvider = element.getUserData(HclFakeElementPsiFactoryKt.FAKE_PROVIDER_KEY);
    if (fakeProvider != null) return fakeProvider;

    return TypeModelProvider.getModel(element).getProviderType(identifier, element);
  }

  @RequiredReadAction
  private static @Nullable BlockData getBlockDataIfProviderFunction(PsiElement element) {
    ProviderDefinedFunction<?> function = HCLDocumentationUtilsKt.asProviderDefinedFunction(element);
    if (function == null) return null;

    String providerName = UtilKt.getNameOrText(Objects.requireNonNull(function.getProvider()));
    String functionName = UtilKt.getNameOrText(Objects.requireNonNull(function.getFunction()));

    ProviderData providerData = getProviderData(function, providerName);
    return new BlockData(functionName, FUNCTION, null, providerData);
  }

  @RequiredReadAction
  private static @Nullable BlockData getBlockDataIfRequiredProvider(PsiElement element) {
    HCLProperty providerProperty = HCLPsiUtil.getRequiredProviderProperty(element);
    if (providerProperty == null) return null;

    String providerName = providerProperty.getName();
    ProviderData providerData = parseToProviderDataFromProperty(providerProperty, providerName);
    return new BlockData(providerName, PROVIDER, null, providerData);
  }

  private static @Nullable ProviderData parseToProviderDataFromProperty(HCLProperty providerProperty, String providerName) {
    if (!(providerProperty.getValue() instanceof HCLObject providerObject)) return null;
    HCLProperty sourceProperty = providerObject.findProperty("source");
    HCLExpression sourceValue = sourceProperty != null ? sourceProperty.getValue() : null;
    if (!(sourceValue instanceof HCLStringLiteral source)) return null;
    HCLProperty versionProperty = providerObject.findProperty("version");
    HCLExpression versionValue = versionProperty != null ? versionProperty.getValue() : null;
    if (!(versionValue instanceof HCLStringLiteral version)) return null;

    String sourceText = source.getValue();
    int slash = sourceText.indexOf('/');
    return new ProviderData(slash >= 0 ? sourceText.substring(0, slash) : sourceText, providerName, version.getValue());
  }
}
