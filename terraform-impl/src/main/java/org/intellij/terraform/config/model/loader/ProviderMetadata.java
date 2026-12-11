// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

import org.intellij.terraform.config.model.ProviderTier;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class ProviderMetadata {
  private final String name;
  private final String namespace;
  private final String fullName;
  private final String source;
  private final String version;
  private final ProviderTier tier;

  public ProviderMetadata() {
    this("", "", "", "", "", ProviderTier.TIER_NONE);
  }

  public ProviderMetadata(String name, String namespace, String fullName, String source, String version, ProviderTier tier) {
    this.name = name;
    this.namespace = namespace;
    this.fullName = fullName;
    this.source = source;
    this.version = version;
    this.tier = tier;
  }

  public String getName() {
    return name;
  }

  public String getNamespace() {
    return namespace;
  }

  public String getFullName() {
    return fullName;
  }

  public String getSource() {
    return source;
  }

  public String getVersion() {
    return version;
  }

  public ProviderTier getTier() {
    return tier;
  }

  @Override
  public boolean equals(@Nullable Object o) {
    if (this == o) return true;
    if (!(o instanceof ProviderMetadata that)) return false;
    return name.equals(that.name) && namespace.equals(that.namespace) && fullName.equals(that.fullName) && source.equals(that.source) &&
           version.equals(that.version) && tier == that.tier;
  }

  @Override
  public int hashCode() {
    return Objects.hash(name, namespace, fullName, source, version, tier);
  }
}
