// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import java.util.function.Predicate;
import consulo.content.scope.SearchScope;
import consulo.ide.navigation.GotoSymbolContributor;
import consulo.language.psi.search.FindSymbolParameters;
import consulo.language.psi.stub.DumbModeAccessType;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.language.psi.stub.IdFilter;
import consulo.navigation.NavigationItem;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class GoToSymbolContributor implements GotoSymbolContributor, DumbAware {

  @Override
  public void processNames(Predicate<String> processor, SearchScope scope, @Nullable IdFilter filter) {
    FileBasedIndex fileIndex = FileBasedIndex.getInstance();
    DumbModeAccessType.RAW_INDEX_DATA_ACCEPTABLE.ignoreDumbMode(() -> {
      fileIndex.processAllKeys(HCLSymbolIndexKt.NAME, processor, scope, filter);
    });
  }

  @Override
  public void processElementsWithName(String name, Predicate<NavigationItem> processor, FindSymbolParameters parameters) {
    SearchScope scope = parameters.getSearchScope();
    SymbolCollector collector = new SymbolCollector(name, parameters.getProject(), scope, processor);
    FileBasedIndex fileIndex = FileBasedIndex.getInstance();
    DumbModeAccessType.RELIABLE_DATA_ONLY.ignoreDumbMode(() -> {
      fileIndex.processValues(HCLSymbolIndexKt.NAME, name, null, collector, scope, parameters.getIdFilter());
    });
  }
}
