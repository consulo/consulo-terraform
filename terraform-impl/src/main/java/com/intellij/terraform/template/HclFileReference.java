// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template;

import com.intellij.terraform.template.psi.TftplFile;
import consulo.annotation.access.RequiredReadAction;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.editor.highlight.HighlightedReference;
import consulo.language.psi.ElementManipulators;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementResolveResult;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileSystemItem;
import consulo.language.psi.PsiPolyVariantReferenceBase;
import consulo.language.psi.ResolveResult;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.search.FilenameIndex;
import consulo.language.util.ModuleUtilCore;
import consulo.terraform.icon.TerraformIconGroup;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.config.model.Module;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

public class HclFileReference extends PsiPolyVariantReferenceBase<PsiElement> implements HighlightedReference {
  private static final String PATH_MODULE_LOCATOR = "${path.module}";

  public HclFileReference(PsiElement psiElement) {
    super(psiElement);
  }

  @Override
  @RequiredReadAction
  public ResolveResult[] multiResolve(boolean incompleteCode) {
    String valueText = ElementManipulators.getValueText(getElement());
    String templateFileName = valueText.substring(valueText.lastIndexOf('/') + 1);
    if (templateFileName.isBlank()) return ResolveResult.EMPTY_ARRAY;

    consulo.module.Module module = ModuleUtilCore.findModuleForFile(Objects.requireNonNull(getElement().getContainingFile()));
    GlobalSearchScope searchScope = module != null
                                    ? GlobalSearchScope.moduleContentScope(module)
                                    : GlobalSearchScope.projectScope(getElement().getProject());
    Collection<VirtualFile> files = FilenameIndex.getVirtualFilesByName(getElement().getProject(), templateFileName, searchScope);
    List<PsiFile> psiFiles = new ArrayList<>(files.size());
    for (VirtualFile file : files) {
      PsiFile psiFile = getElement().getManager().findFile(file);
      if (psiFile != null) {
        psiFiles.add(psiFile);
      }
    }
    return PsiElementResolveResult.createResults(psiFiles);
  }

  @Override
  @RequiredReadAction
  public Object[] getVariants() {
    Module terraformModule = Module.getModule(Objects.requireNonNull(getElement().getContainingFile()).getOriginalFile());
    List<TftplFile> templates = getAllTemplates(terraformModule);
    Object[] result = new Object[templates.size()];
    for (int i = 0; i < templates.size(); i++) {
      result[i] = createTemplateFileLookup(templates.get(i), terraformModule);
    }
    return result;
  }

  @RequiredReadAction
  private static LookupElement createTemplateFileLookup(TftplFile templateFile, Module terraformModule) {
    return LookupElementBuilder.create(templateFile)
      .withInsertHandler((context, item) -> {
        TemplateCompletionData data = computeTemplatePathWithRespectToModuleRoot(templateFile, terraformModule);
        context.getDocument().replaceString(context.getStartOffset(), context.getTailOffset(), data.locator() + "/" + data.relativePath());
      })
      .withIcon(TerraformIconGroup.terraform());
  }

  private static TemplateCompletionData computeTemplatePathWithRespectToModuleRoot(TftplFile templateFile, Module module) {
    PsiFileSystemItem moduleRoot = module.getModuleRoot();
    if (!moduleRoot.isDirectory()) {
      return new TemplateCompletionData("", templateFile.getName());
    }
    else if (moduleRoot.equals(templateFile.getParent())) {
      return new TemplateCompletionData(PATH_MODULE_LOCATOR, templateFile.getName());
    }
    else {
      String modulePath = Objects.requireNonNull(moduleRoot.getVirtualFile()).getPath();
      String templatePath = templateFile.getVirtualFile().getPath();
      String templateRelativePath = removePrefix(removePrefix(templatePath, modulePath), "/");
      return new TemplateCompletionData(PATH_MODULE_LOCATOR, templateRelativePath);
    }
  }

  private static String removePrefix(String text, String prefix) {
    return text.startsWith(prefix) ? text.substring(prefix.length()) : text;
  }

  private static List<TftplFile> getAllTemplates(Module module) {
    TemplateFilesVisitor visitor = new TemplateFilesVisitor();
    module.getModuleRoot().processChildren(visitor);
    return visitor.getResults();
  }

  private record TemplateCompletionData(String locator, String relativePath) {
  }
}
