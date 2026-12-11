// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.psi.impl;

import org.jspecify.annotations.NullMarked;
import consulo.language.ast.IElementType;
import consulo.language.impl.ast.Factory;
import consulo.language.impl.psi.SourceTreeToPsiMap;
import consulo.language.psi.ElementManipulator;
import consulo.language.psi.ElementManipulators;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiNameIdentifierOwner;
import consulo.language.util.IncorrectOperationException;
import consulo.module.content.ProjectRootManager;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;
import java.util.Objects;

@NullMarked
public final class ElementChangeUtil {
  private ElementChangeUtil() {
  }

  public static void doNameReplacement(PsiNameIdentifierOwner elementDecl, PsiElement identifier, String name, IElementType elementType)
    throws IncorrectOperationException {
    if (!elementDecl.isWritable()) {
      throw new IncorrectOperationException("Cannot rename " + elementDecl.getClass().getName() + ": element non-writable");
    }
    else if (!isInProjectContent(elementDecl.getProject(), Objects.requireNonNull(elementDecl.getContainingFile()).getVirtualFile())) {
      throw new IncorrectOperationException("Cannot rename " + elementDecl.getClass().getName() + ": element not in project content");
    }
    else {
      ElementManipulator<PsiElement> manipulator = ElementManipulators.getManipulator(identifier);
      if (manipulator != null) {
        manipulator.handleContentChange(identifier, name);
        return;
      }
      PsiElement replacement =
        SourceTreeToPsiMap.treeElementToPsi(Factory.createSingleLeafElement(elementType, name, null, elementDecl.getManager()));
      if (replacement != null) {
        identifier.replace(replacement);
      }
    }
  }

  private static boolean isInProjectContent(Project project, @Nullable VirtualFile vfile) {
    return vfile == null || ProjectRootManager.getInstance(project).getFileIndex().getModuleForFile(vfile) != null;
  }
}
