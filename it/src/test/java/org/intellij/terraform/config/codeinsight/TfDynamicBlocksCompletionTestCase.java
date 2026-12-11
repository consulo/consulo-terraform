// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.codeinsight;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled("consulo-it has no completion: CompletionService and the lookup live in consulo.ide.impl (not headless)")
public class TfDynamicBlocksCompletionTestCase extends TfBaseCompletionTestCase {
  @Test
  public void testResourceForEachIteratorCompletion() {
  }

  @Test
  public void testResourceSelectFromForEachIteratorCompletion() {
  }

  @Test
  public void testResourceSelectFromForEachValueIteratorCompletion() {
  }
}
