// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.intellij.terraform.config.Constants;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public class ProviderType extends BlockType implements NamedType {
  private final String type;
  private final String namespace;
  private final String version;
  private final String fullName;
  private final ProviderTier tier;

  public ProviderType(String type) {
    this(type, List.of());
  }

  public ProviderType(String type, List<PropertyOrBlockType> properties) {
    this(type, properties, "");
  }

  public ProviderType(String type, List<PropertyOrBlockType> properties, String namespace) {
    this(type, properties, namespace, ProviderTier.TIER_NONE, "", null);
  }

  public ProviderType(String type,
                      List<PropertyOrBlockType> properties,
                      String namespace,
                      ProviderTier tier,
                      String version,
                      @Nullable BlockType blockType) {
    super(Constants.HCL_PROVIDER_IDENTIFIER, 1, blockType, HclTypeModelKt.withDefaults(properties, TfTypeModel.AbstractProvider));
    this.type = type;
    this.namespace = namespace;
    this.version = version;
    this.fullName = namespace + "/" + type;
    this.tier = tier == ProviderTier.TIER_NONE && Constants.OfficialProvidersNamespace.contains(namespace) ? ProviderTier.TIER_OFFICIAL : tier;
  }

  @Override
  public String getType() {
    return type;
  }

  public String getNamespace() {
    return namespace;
  }

  public String getVersion() {
    return version;
  }

  public String getFullName() {
    return fullName;
  }

  public ProviderTier getTier() {
    return tier;
  }

  @Override
  public String toString() {
    return "ProviderType (type='" + type + "' namespace='" + namespace + "' tier='" + tier.getLabel() + "')";
  }

  @Override
  public String getPresentableText() {
    return getLiteral() + " (" + fullName + ": " + version + ") ";
  }

  public static ProviderCoordinates parseCoordinates(String coordinates) {
    String[] stringList = coordinates.split("/", -1);
    return switch (stringList.length) {
      case 3 -> new ProviderCoordinates(stringList[0], stringList[1], stringList[2]);
      case 2 -> new ProviderCoordinates(Constants.REGISTRY_DOMAIN, stringList[0], stringList[1]);
      case 1 -> new ProviderCoordinates("", stringList[0], "hashicorp");
      default -> new ProviderCoordinates("", "", "");
    };
  }

  public static final class ProviderCoordinates {
    private final String registryUrl;
    private final String namespace;
    private final String name;

    public ProviderCoordinates(String registryUrl, String namespace, String name) {
      this.registryUrl = registryUrl;
      this.namespace = namespace;
      this.name = name;
    }

    public String getRegistryUrl() {
      return registryUrl;
    }

    public String getNamespace() {
      return namespace;
    }

    public String getName() {
      return name;
    }

    @Override
    public boolean equals(@Nullable Object o) {
      if (this == o) return true;
      if (!(o instanceof ProviderCoordinates that)) return false;
      return registryUrl.equals(that.registryUrl) && namespace.equals(that.namespace) && name.equals(that.name);
    }

    @Override
    public int hashCode() {
      return Objects.hash(registryUrl, namespace, name);
    }

    @Override
    public String toString() {
      return "ProviderCoordinates(registryUrl=" + registryUrl + ", namespace=" + namespace + ", name=" + name + ")";
    }
  }
}
