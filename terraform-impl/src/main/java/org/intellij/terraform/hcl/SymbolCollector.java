// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl;

import consulo.application.progress.ProgressIndicatorProvider;
import java.util.function.Predicate;
import consulo.content.scope.SearchScope;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.psi.PsiRecursiveVisitor;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.navigation.NavigationItem;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.jspecify.annotations.Nullable;

final class SymbolCollector implements FileBasedIndex.ValueProcessor<Void> {
  private final String name;
  private final SearchScope scope;
  private final Predicate<NavigationItem> processor;
  private final PsiManager psiManager;

  SymbolCollector(String name, Project project, SearchScope scope, Predicate<NavigationItem> processor) {
    this.name = name;
    this.scope = scope;
    this.processor = processor;
    this.psiManager = PsiManager.getInstance(project);
  }

  @Override
  public boolean process(VirtualFile file, @Nullable Void kind) {
    if (!scope.contains(file)) return true;

    PsiFile psiFile = psiManager.findFile(file);
    if (psiFile instanceof HCLFile) {
      psiFile.acceptChildren(new CollectingVisitor());
    }
    return true;
  }

  private class CollectingVisitor extends HCLElementVisitor implements PsiRecursiveVisitor {
    private boolean stop = false;

    @Override
    public void visitElement(HCLElement element) {
      ProgressIndicatorProvider.checkCanceled();
      if (!stop) {
        element.acceptChildren(this);
      }
    }

    @Override
    public void visitProperty(HCLProperty o) {
      if (name.equals(o.getName())) {
        if (!processor.test(o)) {
          stop = true;
          return;
        }
      }
      ProgressIndicatorProvider.checkCanceled();
      HCLExpression value = o.getValue();
      if (value != null) {
        value.accept(this);
      }
    }

    @Override
    public void visitBlock(HCLBlock o) {
      boolean matches = name.equals(o.getFullName());
      if (!matches) {
        for (HCLElement it : o.getNameElements()) {
          if (name.equals(it.getName())) {
            matches = true;
            break;
          }
        }
      }
      if (matches) {
        if (!processor.test(o)) {
          stop = true;
          return;
        }
      }
      ProgressIndicatorProvider.checkCanceled();
      HCLObject object = o.getObject();
      if (object != null) {
        object.acceptChildren(this);
      }
    }
  }
}
