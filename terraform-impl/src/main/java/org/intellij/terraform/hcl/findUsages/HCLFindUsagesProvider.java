// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.findUsages;

import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.cacheBuilder.WordsScanner;
import consulo.language.findUsage.FindUsagesProvider;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiNamedElement;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.HCLParserDefinitionKt;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.jspecify.annotations.Nullable;

@ExtensionImpl
public class HCLFindUsagesProvider implements FindUsagesProvider {
  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }

  @Override
  public @Nullable WordsScanner getWordsScanner() {
    return new HCLWordsScanner(HCLParserDefinitionKt.createHclLexer());
  }

  @Override
  public boolean canFindUsagesFor(PsiElement psiElement) {
    if (!(psiElement instanceof PsiNamedElement) || !(psiElement instanceof HCLElement)) return false;

    if (psiElement instanceof HCLIdentifier) {
      boolean isDynamicIterator =
        HCLPsiUtil.isPropertyValue(psiElement) && TfPsiPatterns.DynamicBlockIterator.accepts(psiElement.getParent());
      boolean isForVariable = TfPsiPatterns.ForVariable.accepts(psiElement);

      if (isDynamicIterator || isForVariable) return true;
    }

    return !TfPsiPatterns.LocalsRootBlock.accepts(psiElement) && !TfPsiPatterns.TerraformRootBlock.accepts(psiElement);
  }

  @Override
  public @Nullable String getHelpId(PsiElement psiElement) {
    return null;
  }

  @Override
  public String getType(PsiElement element) {
    if (!TfPsiPatterns.TerraformFile.accepts(element.getContainingFile())) {
      return getDefaultType(element);
    }

    if (element instanceof HCLBlock block) return getBlockType(block);
    if (element instanceof HCLProperty) return getPropertyType(element);
    if (element instanceof HCLIdentifier identifier) return getIdentifierType(identifier);
    return getDefaultType(element);
  }

  private String getBlockType(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 0);

    if (TfPsiPatterns.RootBlock.accepts(block)) return getRootBlockType(type);
    if (TfPsiPatterns.Backend.accepts(block)) return HCLLocalize.hclfindusagesproviderTypeBackendConfiguration().get();
    return String.valueOf(type);
  }

  private String getRootBlockType(@Nullable String type) {
    if (type == null) return "null";
    return switch (type) {
      case "module" -> HCLLocalize.hclfindusagesproviderTypeModule().get();
      case "variable" -> HCLLocalize.hclfindusagesproviderTypeVariable().get();
      case "output" -> HCLLocalize.hclfindusagesproviderTypeOutputValue().get();
      case "provider" -> HCLLocalize.hclfindusagesproviderTypeProvider().get();
      case "resource" -> HCLLocalize.hclfindusagesproviderTypeResource().get();
      case "data" -> HCLLocalize.hclfindusagesproviderTypeDataSource().get();
      case "terraform" -> HCLLocalize.hclfindusagesproviderTypeTerraformConfiguration().get();
      case "locals" -> HCLLocalize.hclfindusagesproviderTypeLocalValues().get();
      default -> type;
    };
  }

  private String getPropertyType(PsiElement property) {
    if (TfPsiPatterns.LocalsVariable.accepts(property)) return HCLLocalize.hclfindusagesproviderTypeLocalValue().get();
    return HCLLocalize.hclfindusagesproviderTypeProperty().get();
  }

  private String getIdentifierType(HCLIdentifier identifier) {
    if (HCLPsiUtil.isPropertyValue(identifier) && TfPsiPatterns.DynamicBlockIterator.accepts(identifier.getParent())) {
      return HCLLocalize.hclfindusagesproviderTypeDynamicIterator().get();
    }
    if (TfPsiPatterns.ForVariable.accepts(identifier)) {
      return HCLLocalize.hclfindusagesproviderTypeForLoopVariable().get();
    }
    if (identifier.getParent() instanceof HCLProperty) return getPropertyType(identifier.getParent());
    return getDefaultType(identifier);
  }

  private String getDefaultType(PsiElement element) {
    if (element instanceof HCLBlock block) {
      return HCLLocalize.hclfindusagesproviderTypeNamedBlock(String.valueOf(UtilKt.getNameElementUnquoted(block, 0))).get();
    }
    if (element instanceof HCLProperty) return HCLLocalize.hclfindusagesproviderTypeProperty().get();
    if (element instanceof PsiNamedElement) {
      return HCLLocalize.hclfindusagesproviderTypeUntypedNamedElement(element.getClass().getName()).get();
    }
    return HCLLocalize.hclfindusagesproviderTypeUntypedNonPsiNamedElement(element.getNode().getElementType()).get();
  }

  @Override
  public String getDescriptiveName(PsiElement element) {
    String name = element instanceof PsiNamedElement namedElement ? namedElement.getName() : null;
    return name != null ? name : "<Not An PsiNamedElement " + element.getNode().getElementType() + ">";
  }

  @Override
  public String getNodeText(PsiElement element, boolean useFullName) {
    if (useFullName && element instanceof HCLBlock block) {
      return block.getFullName();
    }
    return getDescriptiveName(element);
  }
}
