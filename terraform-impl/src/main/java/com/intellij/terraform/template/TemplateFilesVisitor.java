// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template;

import com.intellij.terraform.template.psi.TftplFile;
import consulo.language.psi.PsiFileSystemItem;
import consulo.language.psi.resolve.PsiFileSystemItemProcessor;
import consulo.util.io.FileUtil;

import java.util.ArrayList;
import java.util.List;

class TemplateFilesVisitor implements PsiFileSystemItemProcessor {
  private final List<TftplFile> myTemplates = new ArrayList<>();

  public List<TftplFile> getResults() {
    return List.copyOf(myTemplates);
  }

  @Override
  public boolean execute(PsiFileSystemItem element) {
    if (element.isDirectory()) {
      element.processChildren(this);
    }
    else if (element instanceof TftplFile tftplFile) {
      myTemplates.add(tftplFile);
    }
    return true;
  }

  @Override
  public boolean acceptItem(String name, boolean isDirectory) {
    if (isDirectory) return true;
    return "tftpl".equals(FileUtil.getExtension(name));
  }
}
