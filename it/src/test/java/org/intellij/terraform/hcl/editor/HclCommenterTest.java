// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.editor;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled("no editor actions headless (Comment with Line Comment is an editor action of consulo.ide.impl)")
public class HclCommenterTest {
  @Test
  public void testLineHashComment() {
  }
}
