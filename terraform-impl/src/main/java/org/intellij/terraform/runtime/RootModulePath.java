// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import java.util.Objects;

public final class RootModulePath {
  private final String path;
  private final String name;

  public RootModulePath(String path, String name) {
    this.path = path;
    this.name = name;
  }

  public String getPath() {
    return path;
  }

  public String getName() {
    return name;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof RootModulePath that)) return false;
    return path.equals(that.path) && name.equals(that.name);
  }

  @Override
  public int hashCode() {
    return Objects.hash(path, name);
  }

  @Override
  public String toString() {
    return "RootModulePath(path=" + path + ", name=" + name + ")";
  }
}
