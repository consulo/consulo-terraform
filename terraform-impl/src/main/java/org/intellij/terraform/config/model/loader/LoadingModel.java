// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

import org.intellij.terraform.config.model.*;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class LoadingModel {
  private final List<ResourceType> resources = new ArrayList<>();
  private final List<DataSourceType> dataSources = new ArrayList<>();
  private final List<ProviderType> providers = new ArrayList<>();
  private final List<ProvisionerType> provisioners = new ArrayList<>();
  private final List<BackendType> backends = new ArrayList<>();
  private final List<TfFunction> functions = new ArrayList<>();
  private final List<TfFunction> providerDefinedFunctions = new ArrayList<>();
  private final List<EphemeralType> ephemeralResources = new ArrayList<>();
  private final List<ActionType> actions = new ArrayList<>();
  private final Map<String, Additional> external = new LinkedHashMap<>();
  private final Map<String, String> loaded = new LinkedHashMap<>();

  public List<ResourceType> getResources() {
    return resources;
  }

  public List<DataSourceType> getDataSources() {
    return dataSources;
  }

  public List<ProviderType> getProviders() {
    return providers;
  }

  public List<ProvisionerType> getProvisioners() {
    return provisioners;
  }

  public List<BackendType> getBackends() {
    return backends;
  }

  public List<TfFunction> getFunctions() {
    return functions;
  }

  public List<TfFunction> getProviderDefinedFunctions() {
    return providerDefinedFunctions;
  }

  public List<EphemeralType> getEphemeralResources() {
    return ephemeralResources;
  }

  public List<ActionType> getActions() {
    return actions;
  }

  public Map<String, Additional> getExternal() {
    return external;
  }

  public Map<String, String> getLoaded() {
    return loaded;
  }

  public static final class Additional {
    private final String name;
    private final @Nullable String description;
    private final @Nullable Hint hint;
    private final @Nullable Boolean optional;
    private final @Nullable Boolean required;

    public Additional(String name) {
      this(name, null, null, null, null);
    }

    public Additional(String name, @Nullable String description, @Nullable Hint hint, @Nullable Boolean optional, @Nullable Boolean required) {
      this.name = name;
      this.description = description;
      this.hint = hint;
      this.optional = optional;
      this.required = required;
    }

    public String getName() {
      return name;
    }

    public @Nullable String getDescription() {
      return description;
    }

    public @Nullable Hint getHint() {
      return hint;
    }

    public @Nullable Boolean getOptional() {
      return optional;
    }

    public @Nullable Boolean getRequired() {
      return required;
    }

    @Override
    public boolean equals(@Nullable Object o) {
      if (this == o) return true;
      if (!(o instanceof Additional that)) return false;
      return name.equals(that.name) && Objects.equals(description, that.description) && Objects.equals(hint, that.hint) &&
             Objects.equals(optional, that.optional) && Objects.equals(required, that.required);
    }

    @Override
    public int hashCode() {
      return Objects.hash(name, description, hint, optional, required);
    }
  }
}
