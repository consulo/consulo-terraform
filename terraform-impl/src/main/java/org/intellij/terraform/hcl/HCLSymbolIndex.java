// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.progress.ProgressIndicatorProvider;
import consulo.index.io.DataIndexer;
import consulo.index.io.EnumeratorStringDescriptor;
import consulo.index.io.ID;
import consulo.index.io.KeyDescriptor;
import consulo.language.file.LanguageFileType;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiRecursiveVisitor;
import consulo.language.psi.stub.DefaultFileTypeSpecificInputFilter;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.language.psi.stub.FileContent;
import consulo.language.psi.stub.ScalarIndexExtension;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.opentofu.OpenTofuFileType;
import org.intellij.terraform.stack.component.TfComponentFileType;
import org.intellij.terraform.stack.deployment.TfDeployFileType;
import org.intellij.terraform.terragrunt.TerragruntFileType;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@ExtensionImpl
public class HCLSymbolIndex extends ScalarIndexExtension<String> {
  private final Set<LanguageFileType> supportedFileTypes =
    Set.of(HclFileType.INSTANCE, TerraformFileType.INSTANCE, OpenTofuFileType.INSTANCE, TerragruntFileType.INSTANCE,
           TfComponentFileType.INSTANCE, TfDeployFileType.INSTANCE);

  @Override
  public ID<String, Void> getName() {
    return HCLSymbolIndexKt.NAME;
  }

  @Override
  public int getVersion() {
    return 0;
  }

  @Override
  public boolean dependsOnFileContent() {
    return true;
  }

  @Override
  public FileBasedIndex.InputFilter getInputFilter() {
    return new DefaultFileTypeSpecificInputFilter(supportedFileTypes.toArray(new LanguageFileType[0])) {
      @Override
      public boolean acceptInput(@Nullable Project project, VirtualFile file) {
        return file.isInLocalFileSystem();
      }
    };
  }

  @Override
  public KeyDescriptor<String> getKeyDescriptor() {
    return EnumeratorStringDescriptor.INSTANCE;
  }

  @Override
  public DataIndexer<String, Void, FileContent> getIndexer() {
    return inputData -> {
      Map<String, Void> map = new HashMap<>();
      if (supportedFileTypes.contains(inputData.getFileType())) {
        PsiFile file = inputData.getPsiFile();
        if (file instanceof HCLFile) {
          file.acceptChildren(new IndexingVisitor(map));
        }
      }
      return map;
    };
  }

  private static class IndexingVisitor extends HCLElementVisitor implements PsiRecursiveVisitor {
    private final Map<String, Void> map;

    IndexingVisitor(Map<String, Void> map) {
      this.map = map;
    }

    @Override
    public void visitElement(HCLElement element) {
      ProgressIndicatorProvider.checkCanceled();
      element.acceptChildren(this);
    }

    @Override
    public void visitProperty(HCLProperty o) {
      map.put(o.getName(), null);
      ProgressIndicatorProvider.checkCanceled();
      HCLExpression value = o.getValue();
      if (value != null) {
        value.accept(this);
      }
    }

    @Override
    public void visitBlock(HCLBlock o) {
      map.put(o.getFullName(), null);
      for (HCLElement el : o.getNameElements()) {
        String name = el != null ? el.getName() : null;
        if (name != null) {
          map.put(name, null);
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
