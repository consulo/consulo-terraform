// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.Set;

public enum ProviderTier {
  TIER_BUILTIN("builtin"),
  TIER_LOCAL("local"),
  TIER_OFFICIAL("official"),
  TIER_PARTNER("partner"),
  TIER_COMMUNITY("community"),
  TIER_NONE("none");

  private final String label;

  ProviderTier(String label) {
    this.label = label;
  }

  public String getLabel() {
    return label;
  }

  public static @Nullable ProviderTier findByLabel(String label) {
    for (ProviderTier entry : values()) {
      if (entry.label.equals(label)) return entry;
    }
    return null;
  }

  public static final Set<ProviderTier> PreferedProviders = EnumSet.of(TIER_BUILTIN, TIER_LOCAL, TIER_OFFICIAL);
}
