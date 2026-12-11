// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.formatter;

public final class HclLanguageCodeStyleSettingsProviderKt {
  private HclLanguageCodeStyleSettingsProviderKt() {
  }

  // already trimmed (the original keeps an indented raw string and trims it on use)
  public static final String SAMPLE = """
    name = value

    block 'name' {
      long_array = [ 'a', 100, "b", 1234567890, 1234567890, 1234567890, 1234567890, 10e100, true, false ]
      arr = []
      empty_object = {}
      one_line_object = { something : "Yep!", other : "Nope!" }
      object = {\s
        yeah : "Yay"
        meh : "Nein"\s
      }
    }

    some_object = {
      echo = true
    }""";
}
