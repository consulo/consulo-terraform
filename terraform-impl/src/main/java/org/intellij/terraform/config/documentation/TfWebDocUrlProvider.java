// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.documentation;

import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.model.TfTypeModel;
import org.jspecify.annotations.Nullable;

public final class TfWebDocUrlProvider extends BaseTfDocUrlProvider {
  public static final TfWebDocUrlProvider INSTANCE = new TfWebDocUrlProvider();

  private static final String PROVIDERS_WEB_DOCS = "https://" + Constants.REGISTRY_DOMAIN + "/providers";

  private TfWebDocUrlProvider() {
  }

  @Override
  protected @Nullable String getDocUrl(BlockData blockData, String context) {
    ProviderData providerData = blockData.getProvider();
    if (providerData == null) return null;
    String baseDocUrl = PROVIDERS_WEB_DOCS + "/" + providerData.getOrg() + "/" + providerData.getProvider() + "/" + providerData.getVersion() + "/docs";
    String parameterAnchor = blockData.getParameter() != null ? "#" + blockData.getParameter() + "-1" : "";
    return switch (context) {
      case PROVIDER -> baseDocUrl + parameterAnchor;
      case RESOURCES, DATASOURCES -> {
        String identifier = blockData.getIdentifier();
        if (identifier == null) yield null;
        yield baseDocUrl + "/" + context + "/" + TfTypeModel.getResourceName(identifier) + parameterAnchor;
      }
      case FUNCTION -> baseDocUrl + "/" + context + "/" + blockData.getIdentifier();
      default -> null;
    };
  }
}
