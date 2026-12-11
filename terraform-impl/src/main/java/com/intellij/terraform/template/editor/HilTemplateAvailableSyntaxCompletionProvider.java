// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.editor;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionProvider;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.util.ProcessingContext;
import consulo.terraform.icon.TerraformIconGroup;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

class HilTemplateAvailableSyntaxCompletionProvider implements CompletionProvider {
  private final Set<String> availableControlStructures = new LinkedHashSet<>(List.of("if", "else", "for", "endif", "endfor"));

  @Override
  @RequiredReadAction
  public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
    List<LookupElement> lookups = new ArrayList<>();
    for (String structure : availableControlStructures) {
      lookups.add(createLookup(structure));
    }
    result.addAllElements(lookups);
  }

  private static LookupElement createLookup(String lookupText) {
    return LookupElementBuilder.create(lookupText)
      .withIcon(TerraformIconGroup.terraform());
  }
}
