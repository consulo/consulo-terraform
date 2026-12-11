// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.documentation.psi;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.language.psi.PsiFile;
import consulo.logging.Logger;
import consulo.project.Project;
import consulo.util.lang.lazy.LazyValue;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.HclTypeModelKt;
import org.intellij.terraform.config.model.NamedType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.ProviderType;
import org.intellij.terraform.config.psi.TfElementGenerator;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

@Singleton
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
public class HclFakeElementPsiFactory {
  private static final Logger LOG = Logger.getInstance(HclFakeElementPsiFactory.class);

  private final Project project;

  private final Supplier<@Nullable HCLBlock> emptyHclBlock = LazyValue.nullable(() -> createFakeHclBlock("", ""));

  private final TfElementGenerator myTfElementGenerator;

  @Inject
  public HclFakeElementPsiFactory(Project project) {
    this.project = project;
    myTfElementGenerator = new TfElementGenerator(project);
  }

  public Project getProject() {
    return project;
  }

  public @Nullable HCLBlock getEmptyHclBlock() {
    return emptyHclBlock.get();
  }

  public @Nullable HCLBlock createFakeHclBlock(NamedType block) {
    return createFakeHclBlock(block, null);
  }

  public @Nullable HCLBlock createFakeHclBlock(NamedType block, @Nullable PsiFile original) {
    ProviderType provider = HclTypeModelKt.getProviderForBlockType((BlockType) block);
    if (provider == null) return null;
    HCLBlock fakeBlock = createFakeHclBlock(block.getLiteral(), block.getType(), original);
    if (fakeBlock == null) return null;
    fakeBlock.putUserData(HclFakeElementPsiFactoryKt.FAKE_PROVIDER_KEY, provider);
    return fakeBlock;
  }

  public @Nullable HCLBlock createFakeHclBlock(String blockName, String blockType) {
    return createFakeHclBlock(blockName, blockType, null);
  }

  public @Nullable HCLBlock createFakeHclBlock(String blockName, String blockType, @Nullable PsiFile original) {
    try {
      return myTfElementGenerator.createBlock(blockName, Map.of(), new String[]{blockType}, original);
    }
    catch (IllegalStateException e) {
      LOG.warn("Failed to create HCLBlock for content: " + blockName + " " + blockType + ". " + e.getMessage());
      LOG.debug(e);
      return null;
    }
  }

  public @Nullable HCLProperty createFakeHclProperty(HCLBlock block, PropertyOrBlockType property) {
    HCLBlock dummyBlock;
    try {
      dummyBlock = myTfElementGenerator.createBlock(
        Objects.requireNonNullElse(UtilKt.getNameElementUnquoted(block, 0), ""),
        Map.of(property.getName(), "\"\""),
        new String[]{
          Objects.requireNonNullElse(UtilKt.getNameElementUnquoted(block, 1), "\"\""),
          Objects.requireNonNullElse(UtilKt.getNameElementUnquoted(block, 2), "\"\"")
        },
        Objects.requireNonNull(block.getContainingFile()).getOriginalFile());
    }
    catch (IllegalStateException e) {
      LOG.warn("Failed to create HCLProperty: " + property + " for block " + block + ". " + e.getMessage());
      LOG.debug(e);
      dummyBlock = null;
    }
    HCLObject dummyObject = dummyBlock != null ? dummyBlock.getObject() : null;
    return dummyObject != null ? dummyObject.findProperty(property.getName()) : null;
  }

}
