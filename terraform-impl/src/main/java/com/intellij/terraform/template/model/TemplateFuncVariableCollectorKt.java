// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.template.model;

import com.intellij.terraform.template.HclFileReference;
import com.intellij.terraform.template.psi.TftplFile;
import consulo.annotation.access.RequiredReadAction;
import consulo.application.util.CachedValue;
import consulo.application.util.CachedValueProvider;
import consulo.application.util.CachedValuesManager;
import consulo.language.cacheBuilder.CacheManager;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiModificationTracker;
import consulo.language.psi.PsiReference;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.search.ReferencesSearch;
import consulo.language.psi.search.UsageSearchContext;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.project.Project;
import consulo.util.dataholder.Key;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.config.TerraformLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLMethodCallExpression;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLSelectExpression;
import org.intellij.terraform.hil.psi.ForCondition;
import org.intellij.terraform.hil.psi.ForVariable;
import org.intellij.terraform.hil.psi.ILSelectFromScopeReferenceProvider;
import org.intellij.terraform.hil.psi.ILTemplateForBlockExpression;
import org.intellij.terraform.hil.psi.ILVariable;
import org.intellij.terraform.opentofu.OpenTofuFileType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

public final class TemplateFuncVariableCollectorKt {
  private static final int EXPECTED_VARIABLES_PARAMETER_INDEX = 1;
  private static final String VARIABLE_ID = "variable";
  private static final String DEFAULT_VARIABLE_VALUE_FIELD = "default";
  private static final String TEMPLATEFILE_FUNCTION_NAME = "templatefile";

  private static final Key<CachedValue<List<VirtualFile>>> SEARCH_SCOPE_KEY = Key.create("TftplTemplateUsageSearchScope");

  private TemplateFuncVariableCollectorKt() {
  }

  @RequiredReadAction
  public static List<TftplVariable> collectAvailableVariables(PsiElement currentNode) {
    List<TftplVariable> result = new ArrayList<>(collectLocalVariables(currentNode));
    result.addAll(collectCallSiteVariables(currentNode));
    return result;
  }

  @RequiredReadAction
  private static List<TftplVariable> collectLocalVariables(PsiElement currentNode) {
    if (!(currentNode.getContainingFile() instanceof TftplFile)) return Collections.emptyList();

    boolean amILoopVariable = isLoopCollection(currentNode);
    List<TftplVariable> result = new ArrayList<>();
    int index = 0;
    ILTemplateForBlockExpression forExpression = PsiTreeUtil.getParentOfType(currentNode, ILTemplateForBlockExpression.class);
    while (forExpression != null) {
      if (!(amILoopVariable && index == 0)) {
        for (ForVariable variable : forExpression.getLoopVariables()) {
          String text = variable.getText();
          result.add(new TftplVariable(text == null ? "" : text, TftplVariableType.LOOP_VARIABLE, variable));
        }
      }
      index++;
      forExpression = PsiTreeUtil.getParentOfType(forExpression, ILTemplateForBlockExpression.class);
    }
    return result;
  }

  private static boolean isLoopCollection(PsiElement currentNode) {
    PsiElement parent = currentNode.getParent();
    return parent instanceof ILVariable && parent.getParent() instanceof ForCondition;
  }

  @RequiredReadAction
  private static List<TftplVariable> collectCallSiteVariables(PsiElement currentNode) {
    PsiFile topLevelFile = InjectedLanguageManager.getInstance(currentNode.getProject()).getTopLevelFile(currentNode);
    if (topLevelFile == null) return Collections.emptyList();
    PsiFile templateFile = topLevelFile.getOriginalFile();

    List<TftplVariable> result = new ArrayList<>();
    for (HCLMethodCallExpression templateFunctionCall : findTemplateUsage(templateFile)) {
      for (HCLProperty variable : collectVariablesFromTemplateFunctionParameters(templateFunctionCall)) {
        result.add(new TftplVariable(variable.getName(), TftplVariableType.EXTERNAL_VARIABLE, variable));
      }
    }
    return result;
  }

  @RequiredReadAction
  public static List<HCLMethodCallExpression> findTemplateUsage(PsiFile templateFile) {
    List<VirtualFile> searchCandidates = getOrComputeSearchScope(templateFile.getProject());
    if (searchCandidates.isEmpty()) return Collections.emptyList();
    GlobalSearchScope narrowedSearchScope = GlobalSearchScope.filesScope(templateFile.getProject(), searchCandidates);
    Collection<PsiReference> references = ReferencesSearch.search(templateFile.getOriginalFile(), narrowedSearchScope, false)
      .filtering(reference -> reference instanceof HclFileReference)
      .findAll();
    List<HCLMethodCallExpression> result = new ArrayList<>();
    for (PsiReference reference : references) {
      HCLMethodCallExpression call = PsiTreeUtil.getParentOfType(reference.getElement(), HCLMethodCallExpression.class);
      if (call != null) {
        result.add(call);
      }
    }
    return result;
  }

  private static List<VirtualFile> getOrComputeSearchScope(Project project) {
    return CachedValuesManager.getManager(project).getCachedValue(project, SEARCH_SCOPE_KEY, () ->
      CachedValueProvider.Result.create(computeSearchScope(project),
                                        PsiModificationTracker.getInstance(project).forLanguage(TerraformLanguage.INSTANCE)), false);
  }

  private static List<VirtualFile> computeSearchScope(Project project) {
    VirtualFile[] files = CacheManager.getInstance(project)
      .getVirtualFilesWithWord(
        TEMPLATEFILE_FUNCTION_NAME,
        UsageSearchContext.IN_CODE,
        GlobalSearchScope.getScopeRestrictedByFileTypes(GlobalSearchScope.projectScope(project),
                                                        TerraformFileType.INSTANCE, OpenTofuFileType.INSTANCE),
        true);
    return List.copyOf(Arrays.asList(files));
  }

  @RequiredReadAction
  private static List<HCLProperty> collectVariablesFromTemplateFunctionParameters(HCLMethodCallExpression templateFunctionCall) {
    List<HCLExpression> providedParameters = templateFunctionCall.getParameterList().getElements();
    if (providedParameters.size() <= EXPECTED_VARIABLES_PARAMETER_INDEX) return Collections.emptyList();

    HCLExpression templateVariables = providedParameters.get(EXPECTED_VARIABLES_PARAMETER_INDEX);
    if (templateVariables instanceof HCLSelectExpression selectExpression) {
      return collectVariablesFromReference(selectExpression);
    }
    else if (templateVariables instanceof HCLObject object) {
      return collectVariablesFromObject(object);
    }
    else {
      return Collections.emptyList();
    }
  }

  @RequiredReadAction
  private static List<HCLProperty> collectVariablesFromReference(HCLSelectExpression templateVariables) {
    HCLExpression field = templateVariables.getField();
    if (field == null) return Collections.emptyList();
    if (!(field.getReference() instanceof ILSelectFromScopeReferenceProvider.VariableReference maybeVariableReference)) {
      return Collections.emptyList();
    }
    PsiElement resolved = maybeVariableReference.resolve();
    if (resolved == null) return Collections.emptyList();
    HCLBlock maybeVariableDeclaration = PsiTreeUtil.getParentOfType(resolved, HCLBlock.class, false);
    if (maybeVariableDeclaration == null) return Collections.emptyList();

    HCLElement[] nameElements = maybeVariableDeclaration.getNameElements();
    if (nameElements.length == 0 || !VARIABLE_ID.equals(nameElements[0].getText())) return Collections.emptyList();
    HCLObject object = maybeVariableDeclaration.getObject();
    if (object == null) return Collections.emptyList();
    HCLProperty defaultPropertyValue = object.findProperty(DEFAULT_VARIABLE_VALUE_FIELD);
    if (defaultPropertyValue == null) return Collections.emptyList();
    if (!(defaultPropertyValue.getValue() instanceof HCLObject propertyValueAsObject)) return Collections.emptyList();
    return collectVariablesFromObject(propertyValueAsObject);
  }

  private static List<HCLProperty> collectVariablesFromObject(HCLObject templateVariables) {
    return templateVariables.getPropertyList();
  }
}
