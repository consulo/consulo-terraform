// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import consulo.language.psi.PsiFileSystemItem;
import consulo.logging.Logger;
import consulo.module.content.ProjectRootManager;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ModuleDetectionUtilKt {
  private ModuleDetectionUtilKt() {
  }

  /**
   * Returns the chain of parents of the file (starting with the file itself) up to the closest content root (inclusive).
   */
  public static List<VirtualFile> getVFSParents(PsiFileSystemItem file) {
    VirtualFile virtualFile = file.getVirtualFile();
    if (virtualFile == null) return List.of();
    return getVFSParents(virtualFile, file.getProject());
  }

  public static List<VirtualFile> getVFSParents(VirtualFile start, Project project) {
    Set<VirtualFile> roots = new HashSet<>(Arrays.asList(ProjectRootManager.getInstance(project).getContentRootsFromAllModules()));

    List<VirtualFile> result = new ArrayList<>();
    VirtualFile parent = start;
    while (parent != null) {
      result.add(parent);
      if (roots.contains(parent)) return result;
      parent = parent.getParent();
    }
    Logger.getInstance(ModuleDetectionUtil.class).debug("'" + start + "' is not under project root nor any module content roots");
    return result;
  }
}
