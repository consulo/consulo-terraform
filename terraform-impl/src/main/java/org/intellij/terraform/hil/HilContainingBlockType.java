// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil;

// References inside import blocks have different resolve/completion logic -> we must remember the original PSI location by employing this enumzx
public enum HilContainingBlockType {
  UNSPECIFIED, IMPORT_OR_MOVED_BLOCK
}
