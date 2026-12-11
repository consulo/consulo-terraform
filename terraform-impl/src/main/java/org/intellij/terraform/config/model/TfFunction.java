// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.stream.Collectors;

public class TfFunction {
  private final String name;
  private final HclType returnType;
  private final Argument[] arguments;
  private final @Nullable String description;
  private final @Nullable VariadicArgument variadic;
  private final @Nullable String providerType;

  public TfFunction(String name, HclType returnType, Argument... arguments) {
    this(name, returnType, arguments, null, null, null);
  }

  public TfFunction(String name,
                    HclType returnType,
                    Argument[] arguments,
                    @Nullable String description,
                    @Nullable VariadicArgument variadic,
                    @Nullable String providerType) {
    this.name = name;
    this.returnType = returnType;
    this.arguments = arguments;
    this.description = description;
    this.variadic = variadic;
    this.providerType = providerType;

    long count = Arrays.stream(arguments).filter(it -> it instanceof VariadicArgument).count();
    assert count == 0 || (count == 1 && arguments[arguments.length - 1] instanceof VariadicArgument) : "Only one (last) argument could be variadic";
  }

  public String getName() {
    return name;
  }

  public HclType getReturnType() {
    return returnType;
  }

  public Argument[] getArguments() {
    return arguments;
  }

  public @Nullable String getDescription() {
    return description;
  }

  public @Nullable VariadicArgument getVariadic() {
    return variadic;
  }

  public @Nullable String getProviderType() {
    return providerType;
  }

  public String getPresentableName() {
    return providerType != null ? "provider::" + providerType + "::" + name : name;
  }

  public String getArgumentsAsText() {
    return Arrays.stream(arguments).map(it -> it.getName() + ": " + it.getType()).collect(Collectors.joining(", ", "(", ")"));
  }
}
