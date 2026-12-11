// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.codeinsight;

import consulo.annotation.access.RequiredReadAction;
import consulo.application.progress.ProgressManager;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import consulo.logging.Logger;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.ObjectType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.hcl.codeinsight.HclObjectKeyCompletionProvider;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class TfPropertyObjectKeyCompletionProvider extends HclObjectKeyCompletionProvider {
  public static final TfPropertyObjectKeyCompletionProvider INSTANCE = new TfPropertyObjectKeyCompletionProvider();

  private static final Logger LOG = Logger.getInstance(TfPropertyObjectKeyCompletionProvider.class);

  private TfPropertyObjectKeyCompletionProvider() {
  }

  @Override
  @RequiredReadAction
  public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
    PsiElement position = parameters.getPosition(); // DQS, SQS or ID
    PsiElement parent = position.getParent(); // Literal or Identifier or Object
    HCLObject obj = PsiTreeUtil.getParentOfType(parent, HCLObject.class, false);
    if (obj == null) return;
    if (parent instanceof HCLStringLiteral || parent instanceof HCLIdentifier) {
      // Do not complete values
      if (HCLPsiUtil.isPartOfPropertyValue(parent)) {
        addPropertyValueCompletions(result, obj);
        return;
      }
    }
    if (LOG.isDebugEnabled()) {
      LOG.debug("TF.TfPropertyObjectKeyCompletionProvider{position=" + position + ", parent=" + parent + ", obj=" + obj + "}");
    }
    PsiElement objParent = obj.getParent();
    if (objParent instanceof HCLProperty) {
      addPropertyCompletions(parameters, result, obj);
    }
    else if (objParent instanceof HCLBlock) {
      addInnerBlockCompletions(parameters, result, obj);
    }
  }

  private static @Nullable String getLeftmostName(PsiElement element) {
    if (element instanceof HCLProperty property) return property.getName();
    if (element instanceof HCLBlock block) return UtilKt.getNameElementUnquoted(block, 0);
    return null;
  }

  private static void addPropertyValueCompletions(CompletionResultSet result, HCLObject obj) {
    PsiElement inner = obj.getParent();
    if (inner == null) return;
    HCLBlock block = UtilKt.getParent(inner, HCLBlock.class, true);
    if (block == null) return;
    if (LOG.isDebugEnabled()) {
      LOG.debug("TF.TfPropertyObjectKeyCompletionProvider.InSomethingValue{block=" + block + ", inner=" + inner + "}");
    }

    String name = getLeftmostName(inner);
    if (name == null) return;
    String type = UtilKt.getNameElementUnquoted(block, 0);

    if (name.equals("providers") && Objects.equals(type, "module")) {
      Module module = ExtensionsKt.getTerraformModule(block);
      List<String> providers = module.getProviderReferenceNames();
      List<LookupElement> elements = new ArrayList<>();
      for (String it : providers) {
        elements.add(LookupElementBuilder.create(it).withInsertHandler(QuoteInsertHandler.INSTANCE));
      }
      result.addAllElements(elements);
    }
  }

  private static void addPropertyCompletions(CompletionParameters parameters, CompletionResultSet result, HCLObject obj) {
    if (!(obj.getParent() instanceof HCLProperty property)) return;
    HCLBlock block = PsiTreeUtil.getParentOfType(property, HCLBlock.class);
    if (block == null) return;
    if (LOG.isDebugEnabled()) {
      LOG.debug("TF.TfPropertyObjectKeyCompletionProvider.Property{block=" + block + ", inner-property=" + property + "}");
    }

    String type = UtilKt.getNameElementUnquoted(block, 0);
    // TODO: Replace with 'ReferenceHint'
    if (property.getName().equals("providers") && Objects.equals(type, "module")) {
      handleModuleProvidersMapping(block, parameters, obj, result);
    }
    else if (Objects.equals(type, "module")) {
      List<String> pathToRoot = pathToRootObject(property);
      Collections.reverse(pathToRoot);
      ObjectType objTypeProperty = findObjectTypeInModule(block, pathToRoot);
      Map<String, @Nullable HclType> elements = objTypeProperty != null ? objTypeProperty.getElements() : null;
      if (elements == null) return;
      List<LookupElement> lookups = new ArrayList<>();
      for (Map.Entry<String, @Nullable HclType> entry : elements.entrySet()) {
        PropertyType propertyType = new PropertyType(entry.getKey(), entry.getValue() != null ? entry.getValue() : Types.Any);
        lookups.add(TfCompletionUtil.createPropertyOrBlockType(propertyType));
      }
      result.addAllElements(lookups);
    }
  }

  private static List<String> pathToRootObject(HCLProperty element) {
    List<String> result = new ArrayList<>();
    HCLProperty current = element;
    while (current != null) {
      result.add(current.getName());
      ProgressManager.checkCanceled();
      PsiElement currentParent = current.getParent();
      if (currentParent instanceof HCLObject && currentParent.getParent() instanceof HCLProperty next) {
        current = next;
      }
      else {
        current = null;
      }
    }
    return result;
  }

  private static @Nullable ObjectType findObjectTypeInModule(HCLBlock block, List<String> pathFromRoot) {
    Module module = Module.getAsModuleBlock(block);
    if (module == null) return null;
    List<Variable> variables = module.findVariables(pathFromRoot.get(0));
    ObjectType current = !variables.isEmpty() && variables.get(0).getType() instanceof ObjectType objectType ? objectType : null;
    for (String pathElement : pathFromRoot.subList(1, pathFromRoot.size())) {
      Map<String, @Nullable HclType> elements = current != null ? current.getElements() : null;
      if (elements != null && elements.get(pathElement) instanceof ObjectType next) {
        current = next;
      }
      else {
        return current;
      }
    }
    return current;
  }

  private static void addInnerBlockCompletions(CompletionParameters parameters, CompletionResultSet result, HCLObject obj) {
    HCLBlock innerBlock = PsiTreeUtil.getParentOfType(obj, HCLBlock.class);
    if (innerBlock == null) return;
    HCLBlock block = PsiTreeUtil.getParentOfType(innerBlock, HCLBlock.class, true);
    if (block == null) return;
    if (LOG.isDebugEnabled()) {
      LOG.debug("TF.TfPropertyObjectKeyCompletionProvider.Block{block=" + block + ", inner-block=" + block + "}");
    }

    String type = UtilKt.getNameElementUnquoted(block, 0);
    // TODO: Replace with 'ReferenceHint'
    if (innerBlock.getName().equals("providers") && Objects.equals(type, "module")) {
      handleModuleProvidersMapping(block, parameters, obj, result);
    }
  }

  private static void handleModuleProvidersMapping(HCLBlock block, CompletionParameters parameters, HCLObject obj, CompletionResultSet result) {
    Module module = Module.getAsModuleBlock(block);
    if (module == null) return;
    String incomplete = TfCompletionUtil.getIncomplete(parameters);
    List<String> defined = new ArrayList<>();
    for (HCLProperty property : TfCompletionUtil.getOriginalObject(parameters, obj).getPropertyList()) {
      defined.add(property.getName());
    }
    List<LookupElement> lookups = new ArrayList<>();
    for (String it : module.getProviderReferenceNames()) {
      if (!defined.contains(it) || (incomplete != null && it.contains(incomplete))) {
        lookups.add(LookupElementBuilder.create(it).withInsertHandler(ResourcePropertyInsertHandler.INSTANCE));
      }
    }
    result.addAllElements(lookups);
  }
}
