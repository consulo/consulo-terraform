// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.language.psi.EmptyResolveMessageProvider;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceBase;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.util.ProcessingContext;
import consulo.localize.LocalizeValue;
import consulo.util.collection.SmartList;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtilKt;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.SelectExpression;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;

public final class ResourceEachVariableReferenceProvider extends PsiReferenceProvider {
  public static final ResourceEachVariableReferenceProvider INSTANCE = new ResourceEachVariableReferenceProvider();

  private ResourceEachVariableReferenceProvider() {
  }

  private static @Nullable HCLProperty findForEach(HCLBlock block) {
    HCLObject object = block.getObject();
    return object != null ? object.findProperty("for_each") : null;
  }

  private static @Nullable HCLExpression findForEachValue(HCLBlock block) {
    HCLProperty forEach = findForEach(block);
    return forEach != null ? forEach.getValue() : null;
  }

  @Override
  public PsiReference[] getReferencesByElement(PsiElement id, ProcessingContext context) {
    if (!(id instanceof Identifier identifier)) return PsiReference.EMPTY_ARRAY;
    String name = identifier.getName();
    if (name == null) return PsiReference.EMPTY_ARRAY;
    if (!name.equals("each")) return PsiReference.EMPTY_ARRAY;

    HCLElement host = ILExpressionBaseKt.getHCLHost(identifier);
    if (host == null) return PsiReference.EMPTY_ARRAY;

    if (!(id.getParent() instanceof SelectExpression<?> parent)) return PsiReference.EMPTY_ARRAY;
    if (parent.getFrom() != id) return PsiReference.EMPTY_ARRAY;

    HCLBlock block = HCLPsiUtilKt.getContainingResourceOrDataSourceOrModule(host);
    if (block == null) return PsiReference.EMPTY_ARRAY;

    // Don't report reference if inside dynamic block with iterator with name 'each'
    if (DynamicBlockVariableReferenceProvider.INSTANCE.getDynamicWithIteratorName(host, name) != null) return PsiReference.EMPTY_ARRAY;

    HCLProperty for_each = findForEach(block);
    if (for_each == null) {
      return new PsiReference[]{new EachNotAllowedReference(id)};
    }

    return new PsiReference[]{new ResourceEachVariableReference(identifier)};
  }

  private static class EachNotAllowedReference extends PsiReferenceBase<PsiElement> implements EmptyResolveMessageProvider {
    EachNotAllowedReference(PsiElement element) {
      super(element, false);
    }

    @Override
    public @Nullable PsiElement resolve() {
      return null;
    }

    @Override
    public LocalizeValue buildUnresolvedMessage(String referenceText) {
      return LocalizeValue.localizeTODO(
        "The \"each\" object can be used only in \"resource\"/\"data\"/\"module\" blocks, and only when the \"for_each\" argument is set");
    }
  }

  public static class ResourceEachVariableReference extends HCLElementLazyReferenceBase<Identifier> implements SpeciallyHandledPsiReference {
    public ResourceEachVariableReference(Identifier id) {
      super(id, false);
    }

    @Override
    public List<? extends PsiElement> resolve(boolean incompleteCode, boolean includeFake) {
      Identifier element = getElement();
      if (!(element.getParent() instanceof SelectExpression<?> parent)) return Collections.emptyList();
      if (parent.getFrom() != element) return Collections.emptyList();
      HCLElement host = ILExpressionBaseKt.getHCLHost(element);
      if (host == null) return Collections.emptyList();
      String name = element.getName();
      if (name == null) return Collections.emptyList();

      HCLBlock block = HCLPsiUtilKt.getContainingResourceOrDataSourceOrModule(host);
      if (block == null) return Collections.emptyList();
      if (findForEach(block) == null) return Collections.emptyList();

      return List.of(new FakeHCLProperty(name, block));
    }

    @Override
    public void collectReferences(PsiElement element, String name, List<PsiReference> found) {
      if (name.equals("key")) {
        // No refs, kinda 'fake' property
        found.add(new HCLElementLazyReference<>(element, true, (ref, incomplete, fake) -> {
          HCLElement host = element instanceof BaseExpression expression ? ILExpressionBaseKt.getHCLHost(expression) : null;
          if (host == null) return Collections.emptyList();
          HCLBlock block = HCLPsiUtilKt.getContainingResourceOrDataSourceOrModule(host);
          if (block == null) return Collections.emptyList();
          HCLExpression value = findForEachValue(block);
          return value != null ? List.of(value) : Collections.emptyList();
        }));
      }
      else if (name.equals("value")) {
        if (element instanceof Identifier identifier) {
          found.add(new DynamicValueReference(identifier));
        }
      }
      else {
        found.add(new DynamicBlockVariableReferenceProvider.UnknownIteratorFieldReference(element, true));
      }
    }
  }

  public static class DynamicValueReference extends HCLElementLazyReferenceBase<Identifier> implements SpeciallyHandledPsiReference {
    public DynamicValueReference(Identifier e) {
      super(e, false);
    }

    @Override
    public void collectReferences(PsiElement element, String name, List<PsiReference> found) {
      if (!(element instanceof Identifier identifier)) return;
      found.add(new HCLElementLazyReference<>(identifier, false, (ref, incomplete, fake) -> {
        String refName = ref.getElement().getName();
        if (refName == null) return Collections.emptyList();
        HCLElement host = ILExpressionBaseKt.getHCLHost(identifier);
        if (host == null) return Collections.emptyList();
        HCLBlock block = HCLPsiUtilKt.getContainingResourceOrDataSourceOrModule(host);
        if (block == null) return Collections.emptyList();
        HCLExpression value = findForEachValue(block);
        SmartList<HCLElement> result = new SmartList<>();
        if (value == null) {
          if (fake) result.add(new FakeHCLProperty(refName, block));
        }
        else {
          ILSelectFromSomethingReferenceProvider.INSTANCE.resolveForEachValueInner(value, refName, result, fake, block, new HashSet<>());
        }
        return result;
      }));
    }

    @Override
    public List<? extends PsiElement> resolve(boolean incompleteCode, boolean includeFake) {
      HCLElement host = ILExpressionBaseKt.getHCLHost(getElement());
      if (host == null) return Collections.emptyList();
      HCLBlock block = HCLPsiUtilKt.getContainingResourceOrDataSourceOrModule(host);
      if (block == null) return Collections.emptyList();
      HCLExpression value = findForEachValue(block);
      return value != null ? List.of(value) : Collections.emptyList();
    }
  }
}
