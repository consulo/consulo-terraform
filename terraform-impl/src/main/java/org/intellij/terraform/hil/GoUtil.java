// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

import java.util.regex.Pattern;

public final class GoUtil {
  /*
  func ParseBool(str string) (bool, error) {
    switch str {
    case "1", "t", "T", "true", "TRUE", "True":
      return true, nil
    case "0", "f", "F", "false", "FALSE", "False":
      return false, nil
    }
    return false, syntaxError("ParseBool", str)
  }
   */
  private static final Pattern Boolean_Pattern = Pattern.compile("[01tfTF]|true|True|TRUE|false|False|FALSE");

  private GoUtil() {
  }

  public static boolean isBoolean(String text) {
    return Boolean_Pattern.matcher(text).matches();
  }
}
