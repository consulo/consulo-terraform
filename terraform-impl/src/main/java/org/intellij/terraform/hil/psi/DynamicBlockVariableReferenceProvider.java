// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.psi.EmptyResolveMessageProvider;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceBase;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import consulo.localize.LocalizeValue;
import consulo.util.collection.SmartList;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLForArrayExpression;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLMethodCallExpression;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.SelectExpression;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.List;

public final class DynamicBlockVariableReferenceProvider extends PsiReferenceProvider {
  public static final DynamicBlockVariableReferenceProvider INSTANCE = new DynamicBlockVariableReferenceProvider();

  private DynamicBlockVariableReferenceProvider() {
  }

  @Override
  public PsiReference[] getReferencesByElement(PsiElement id, ProcessingContext context) {
    if (!(id instanceof Identifier identifier)) return PsiReference.EMPTY_ARRAY;
    HCLElement host = ILExpressionBaseKt.getHCLHost(identifier);
    if (host == null) return PsiReference.EMPTY_ARRAY;

    if (!(id.getParent() instanceof SelectExpression<?> parent)) return PsiReference.EMPTY_ARRAY;
    if (parent.getFrom() != id) return PsiReference.EMPTY_ARRAY;

    if (PsiTreeUtil.findFirstParent(host, it -> TfPsiPatterns.DynamicBlockContent.accepts(it)) == null) {
      // Either in 'content' or in 'labels'
      if (!(PsiTreeUtil.findFirstParent(host, it -> TfPsiPatterns.DynamicLabels.accepts(it)) instanceof HCLProperty labels)) {
        return PsiReference.EMPTY_ARRAY;
      }
      if (!PsiTreeUtil.isAncestor(labels.getValue(), host, false)) return PsiReference.EMPTY_ARRAY;
    }
    String name = identifier.getName();
    if (name == null) return PsiReference.EMPTY_ARRAY;
    if (getDynamicWithIteratorName(host, name) == null) return PsiReference.EMPTY_ARRAY;
    return new PsiReference[]{new DynamicBlockNameVariableReference(identifier)};
  }

  private static String getIteratorName(HCLBlock dynamic, @Nullable HCLIdentifier iteratorPropertyValue) {
    return iteratorPropertyValue != null ? iteratorPropertyValue.getId() : dynamic.getName();
  }

  private static @Nullable HCLIdentifier getIteratorPropertyValue(HCLBlock dynamic) {
    HCLObject object = dynamic.getObject();
    HCLProperty iterator = object != null ? object.findProperty("iterator") : null;
    return iterator != null && iterator.getValue() instanceof HCLIdentifier identifier ? identifier : null;
  }

  private static @Nullable HCLExpression getForEachValue(HCLBlock dynamic) {
    HCLObject object = dynamic.getObject();
    HCLProperty forEach = object != null ? object.findProperty("for_each") : null;
    return forEach != null ? forEach.getValue() : null;
  }

  public @Nullable HCLBlock getDynamicWithIteratorName(HCLElement host, String name) {
    List<HCLBlock> dynamics = PsiTreeUtil.collectParents(host, HCLBlock.class, true, it -> false);
    for (HCLBlock dynamic : dynamics) {
      if (!TfPsiPatterns.DynamicBlock.accepts(dynamic)) continue;
      HCLIdentifier iteratorPropertyValue = getIteratorPropertyValue(dynamic);
      String iterator = getIteratorName(dynamic, iteratorPropertyValue);
      if (iterator.equals(name)) {
        return dynamic;
      }
    }
    return null;
  }

  public static class DynamicBlockNameVariableReference extends HCLElementLazyReferenceBase<Identifier> implements SpeciallyHandledPsiReference {
    public DynamicBlockNameVariableReference(Identifier id) {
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
      HCLBlock dynamic = INSTANCE.getDynamicWithIteratorName(host, name);
      if (dynamic == null) return Collections.emptyList();
      HCLIdentifier iteratorPropertyValue = getIteratorPropertyValue(dynamic);
      String iterator = getIteratorName(dynamic, iteratorPropertyValue);
      if (!iterator.equals(element.getName())) {
        return Collections.emptyList();
      }
      if (iteratorPropertyValue != null) {
        return List.of(iteratorPropertyValue);
      }
      return List.of(new FakeHCLProperty(iterator, dynamic));
    }

    @Override
    public void collectReferences(PsiElement element, String name, List<PsiReference> found) {
      if (name.equals("key")) {
        // No refs, kinda 'fake' property
      }
      else if (name.equals("value")) {
        if (element instanceof Identifier identifier) {
          String iteratorName = this.getElement().getName();
          assert iteratorName != null;
          found.add(new DynamicValueReference(identifier, iteratorName));
        }
      }
      else {
        found.add(new UnknownIteratorFieldReference(element, false));
      }
    }
  }

  static class UnknownIteratorFieldReference extends PsiReferenceBase<PsiElement> implements EmptyResolveMessageProvider {
    UnknownIteratorFieldReference(PsiElement element, boolean soft) {
      super(element, soft);
    }

    @Override
    public @Nullable PsiElement resolve() {
      return null;
    }

    @Override
    public LocalizeValue buildUnresolvedMessage(String referenceText) {
      return LocalizeValue.localizeTODO("Unknown iterator field " + referenceText);
    }

    @Override
    public Object[] getVariants() {
      return new Object[]{LookupElementBuilder.create("key"), LookupElementBuilder.create("value")};
    }
  }

  public static class DynamicValueReference extends HCLElementLazyReferenceBase<Identifier> implements SpeciallyHandledPsiReference {
    private final String dynamicIteratorName;

    public DynamicValueReference(Identifier e, String dynamicIteratorName) {
      super(e, false);
      this.dynamicIteratorName = dynamicIteratorName;
    }

    @Override
    public void collectReferences(PsiElement element, String name, List<PsiReference> found) {
      if (!(element instanceof Identifier identifier)) return;
      found.add(new HCLElementLazyReference<>(identifier, false, (ref, incomplete, fake) -> {
        String refName = ref.getElement().getName();
        if (refName == null) return Collections.emptyList();
        HCLElement host = element instanceof BaseExpression expression ? ILExpressionBaseKt.getHCLHost(expression) : null;
        if (host == null) return Collections.emptyList();
        HCLBlock dynamic = INSTANCE.getDynamicWithIteratorName(host, dynamicIteratorName);
        if (dynamic == null) return Collections.emptyList();
        HCLExpression value = getForEachValue(dynamic);
        SmartList<HCLElement> result = new SmartList<>();
        if (value == null) {
          if (fake) result.add(new FakeHCLProperty(refName, dynamic));
        }
        else if (value instanceof HCLForArrayExpression forArray) {
          if (forArray.getExpression() instanceof HCLObject object) {
            ILSelectFromSomethingReferenceProvider.INSTANCE.collectReferences(object, refName, result, fake);
          }
        }
        else if (value instanceof HCLArray) {
          ILSelectFromSomethingReferenceProvider.INSTANCE.collectReferences(value, refName, result, fake);
        }
        else if (value instanceof HCLMethodCallExpression) {
          if (fake) result.add(new FakeHCLProperty(refName, dynamic));
        }
        else {
          // e.g. 'var.something' reference
          for (PsiReference r : HCLPsiUtil.getReferencesSelectAware(value)) {
            for (PsiElement resolved : ILSelectFromSomethingReferenceProviderKt.resolve(r, incomplete, fake)) {
              ILSelectFromSomethingReferenceProvider.INSTANCE.collectReferences(resolved, refName, result, fake);
            }
          }
        }
        return result;
      }));
    }

    @Override
    public List<? extends PsiElement> resolve(boolean incompleteCode, boolean includeFake) {
      Identifier element = getElement();
      HCLElement host = ILExpressionBaseKt.getHCLHost(element);
      if (host == null) return Collections.emptyList();
      HCLBlock dynamic = INSTANCE.getDynamicWithIteratorName(host, dynamicIteratorName);
      if (dynamic == null) return Collections.emptyList();
      HCLExpression value = getForEachValue(dynamic);
      return value != null ? List.of(value) : Collections.emptyList();
    }
  }
}
