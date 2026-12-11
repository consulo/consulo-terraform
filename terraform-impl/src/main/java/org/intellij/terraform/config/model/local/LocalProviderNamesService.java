// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.local;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.application.Application;
import consulo.index.io.data.DataExternalizer;
import consulo.index.io.data.DataInputOutputUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiRecursiveElementVisitor;
import consulo.language.psi.stub.gist.GistManager;
import consulo.language.psi.stub.gist.PsiFileGist;
import jakarta.inject.Singleton;
import org.intellij.terraform.config.model.ProviderType;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLProperty;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@ServiceAPI(ComponentScope.APPLICATION)
@ServiceImpl
@Singleton
public class LocalProviderNamesService {

  public static LocalProviderNamesService getInstance() {
    return Application.get().getInstance(LocalProviderNamesService.class);
  }

  private final PsiFileGist<Map<String, String>> providersNamesGist =
    GistManager.getInstance().newPsiFileGist("TF_PROVIDER_LIST", 1, new DataExternalizer<Map<String, String>>() {
      @Override
      public void save(DataOutput out, Map<String, String> value) throws IOException {
        DataInputOutputUtil.writeMap(out, value, out::writeUTF, out::writeUTF);
      }

      @Override
      public Map<String, String> read(DataInput input) throws IOException {
        return DataInputOutputUtil.readMap(input, input::readUTF, input::readUTF);
      }
    }, psiFile -> {
      Map<String, String> localNames = new LinkedHashMap<>();
      HCLBlock terraformRootBlock = TfTypeModel.getTerraformBlockInModule(psiFile);
      if (terraformRootBlock != null) {
        terraformRootBlock.accept(new RequiredProvidersVisitor(localNames));
      }
      return localNames;
    });

  public PsiFileGist<Map<String, String>> getProvidersNamesGist() {
    return providersNamesGist;
  }

  private static class RequiredProvidersVisitor extends PsiRecursiveElementVisitor {
    private final Map<String, String> localNames;

    RequiredProvidersVisitor(Map<String, String> localNames) {
      this.localNames = localNames;
    }

    @Override
    public void visitElement(PsiElement element) {
      if (TfPsiPatterns.RequiredProvidersProperty.accepts(element)) {
        HCLProperty property = (HCLProperty)element;
        String localName = property.getName();
        HCLExpression value = property.getValue();
        HCLProperty source = null;
        if (value != null) {
          for (PsiElement child : value.getChildren()) {
            if (TfPsiPatterns.RequiredProvidersSource.accepts(child)) {
              source = child instanceof HCLProperty hclProperty ? hclProperty : null;
              break;
            }
          }
        }
        HCLExpression sourceValue = source != null ? source.getValue() : null;
        String name = sourceValue != null ? sourceValue.getName() : null;
        if (name != null) {
          ProviderType.ProviderCoordinates coordinates = ProviderType.parseCoordinates(name);
          localNames.put(localName, coordinates.getNamespace() + "/" + coordinates.getName());
        }
      }
      element.acceptChildren(this);
    }
  }
}
