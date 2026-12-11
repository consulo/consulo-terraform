// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.version;

import java.util.regex.Pattern;

// Based on github.com/hashicorp/go-version
public final class VersionKt {
  private VersionKt() {
  }

  public static final String VersionRegexpRaw = "v?([0-9]+(\\.[0-9]+)*?)" +
                                                "(-([0-9]+[0-9A-Za-z\\-~]*(\\.[0-9A-Za-z\\-~]+)*)|(-?([A-Za-z\\-~]+[0-9A-Za-z\\-~]*(\\.[0-9A-Za-z\\-~]+)*)))?" +
                                                "(\\+([0-9A-Za-z\\-~]+(\\.[0-9A-Za-z\\-~]+)*))?";

  public static final Pattern VersionRegexp = Pattern.compile("^" + VersionRegexpRaw + "$");
}
