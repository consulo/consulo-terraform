// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu;

import java.util.Set;

public final class OpenTofuConstants {

  public static final String TOFU_ENCRYPTION = "encryption";
  public static final String TOFU_KEY_PROVIDER = "key_provider";
  public static final String TOFU_ENCRYPTION_METHOD_BLOCK = "method";
  public static final String TOFU_KEYS_PROPERTY = "keys";
  public static final String TOFU_STATE_BLOCK = "state";
  public static final String TOFU_PLAN_BLOCK = "plan";
  public static final String TOFU_FALLBACK_BLOCK = "fallback";
  public static final String TOFU_ENCRYPTION_METHOD_PROPERTY = "method";

  public static final Set<String> OpenTofuScopes = Set.of(TOFU_KEY_PROVIDER, TOFU_ENCRYPTION_METHOD_BLOCK);

  private OpenTofuConstants() {
  }
}
