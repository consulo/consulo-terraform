// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.application.Application;
import consulo.application.progress.ProgressManager;
import consulo.language.pattern.ElementPattern;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import consulo.logging.attachment.Attachment;
import consulo.logging.attachment.AttachmentFactory;
import consulo.logging.attachment.RuntimeExceptionWithAttachments;
import consulo.util.collection.SmartList;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.ContainerType;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.MapType;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.ObjectType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.TupleType;
import org.intellij.terraform.config.model.TypeModelProvider;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.navigation.HCLQualifiedNameProvider;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLContainer;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLForArrayExpression;
import org.intellij.terraform.hcl.psi.HCLForIntro;
import org.intellij.terraform.hcl.psi.HCLForObjectExpression;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLMethodCallExpression;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLSelectExpression;
import org.intellij.terraform.hcl.psi.common.BaseExpression;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.IndexSelectExpression;
import org.intellij.terraform.hcl.psi.common.SelectExpression;
import org.intellij.terraform.hil.HILImportBlockUtilsKt;
import org.intellij.terraform.hil.HilContainingBlockType;
import org.intellij.terraform.hil.patterns.HILPatterns;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class ILSelectFromSomethingReferenceProvider extends PsiReferenceProvider {
  public static final ILSelectFromSomethingReferenceProvider INSTANCE = new ILSelectFromSomethingReferenceProvider();

  private final List<ElementPattern<? extends PsiElement>> providerNameContexts = List.of(
    TfPsiPatterns.ResourceProviderProperty,
    TfPsiPatterns.PropertyUnderModuleProviders,
    TfPsiPatterns.ProviderConfigurationAliases
  );

  private ILSelectFromSomethingReferenceProvider() {
  }

  private static @Nullable Module getModule(PsiElement element) {
    if (!(element instanceof BaseExpression expression)) return null;
    HCLElement host = ILExpressionBaseKt.getHCLHost(expression);
    return host != null ? ExtensionsKt.getTerraformModule(host) : null;
  }

  @Override
  public PsiReference[] getReferencesByElement(PsiElement element, ProcessingContext context) {
    if (!(element instanceof BaseExpression baseExpression)) return PsiReference.EMPTY_ARRAY;
    String name = ILSelectFromSomethingReferenceProviderKt.getSelectFieldText(baseExpression);
    if (name == null) return PsiReference.EMPTY_ARRAY;

    HCLElement host = ILExpressionBaseKt.getHCLHost(baseExpression);
    if (host == null) return PsiReference.EMPTY_ARRAY;

    if (!(element.getParent() instanceof SelectExpression<?> parent)) return PsiReference.EMPTY_ARRAY;

    if (parent.getFrom() == element && TfCompletionUtil.Scopes.contains(name)) return PsiReference.EMPTY_ARRAY;

    if (HCLPsiUtil.isPartOfPropertyKey(element)) return PsiReference.EMPTY_ARRAY;

    // TODO: Properly support index expressions
    boolean indexed = parent.getFrom() instanceof IndexSelectExpression<?>;
    BaseExpression expression = ILSelectFromSomethingReferenceProviderKt.getGoodLeftElement(parent, baseExpression);
    if (expression == null) {
      // v is leftmost, no idea what to do
      return PsiReference.EMPTY_ARRAY;
    }

    PsiReference[] references = HCLPsiUtil.getReferencesSelectAware(expression);
    if (references.length != 0) {
      // If we select variable from resource or data provider
      // or some other element which references another property/block
      SmartList<PsiReference> refs = new SmartList<>();

      // Bypass references to the right of index/star
      if (ILSelectFromSomethingReferenceProviderKt.isStarOrNumber(name)) {
        List<PsiReference> bypass = new ArrayList<>();
        for (PsiReference reference : references) {
          PsiReference r = ILSelectFromSomethingReferenceProviderKt.getBypassReference(element, reference);
          if (r != null) bypass.add(r);
        }
        return bypass.toArray(PsiReference.EMPTY_ARRAY);
      }

      for (PsiReference reference : references) {
        if (reference instanceof SpeciallyHandledPsiReference speciallyHandled) {
          speciallyHandled.collectReferences(element, name, refs);
        }
        else {
          refs.add(new HCLElementLazyReference<>(element, false, (ref, incompleteCode, fake) -> {
            HilContainingBlockType containingBlockType = HILImportBlockUtilsKt.guessContainingBlockType(baseExpression);
            SmartList<PsiElement> resolved = ILSelectFromSomethingReferenceProviderKt.resolve(reference, incompleteCode, fake);
            SmartList<HCLElement> found = new SmartList<>();
            for (PsiElement it : resolved) {
              PsiElement from = it;
              if (indexed && it instanceof HCLProperty property && property.getValue() instanceof HCLArray arr) {
                List<HCLObject> objects = new ArrayList<>();
                for (HCLExpression e : arr.getElements()) {
                  if (e instanceof HCLObject o) objects.add(o);
                }
                if (!objects.isEmpty()) {
                  for (HCLObject o : objects) {
                    collectReferences(o, name, found, fake, containingBlockType);
                  }
                  return found;
                }
                List<HCLExpression> elements = arr.getElements();
                from = elements.isEmpty() ? it : elements.get(0);
              }
              collectReferences(from, name, found, fake, containingBlockType);
            }
            return found;
          }));
        }
      }
      return refs.toArray(PsiReference.EMPTY_ARRAY);
    }

    HCLProperty hostProperty = PsiTreeUtil.getParentOfType(host, HCLProperty.class);
    for (ElementPattern<? extends PsiElement> pattern : providerNameContexts) {
      if (pattern.accepts(hostProperty)) {
        return PsiReference.EMPTY_ARRAY;
      }
    }

    // Rest logic would try to find resource or data provider by element text
    String ev = ILSelectFromSomethingReferenceProviderKt.getSelectFieldText(expression);
    if (ev == null) return PsiReference.EMPTY_ARRAY;

    if (HILPatterns.IlseDataSource.accepts(parent)) {
      return new PsiReference[]{new HCLElementLazyReference<>(element, false, (ref, incomplete, fake) -> {
        Module module = getModule(ref.getElement());
        String fieldText = ILSelectFromSomethingReferenceProviderKt.getSelectFieldText(baseExpression);
        assert fieldText != null;
        return module != null ? module.getDefinedDataSources(ev, fieldText) : Collections.emptyList();
      })};
    }
    else if (HILPatterns.IlseEphemeralResource.accepts(parent)) {
      return new PsiReference[]{new HCLElementLazyReference<>(element, false, (ref, incomplete, fake) -> {
        Module module = getModule(ref.getElement());
        return module != null
               ? module.getDefinedEphemeralResources(ev, ILSelectFromSomethingReferenceProviderKt.getSelectFieldText(baseExpression))
               : Collections.emptyList();
      })};
    }
    else if (HILPatterns.IlseAction.accepts(parent)) {
      return new PsiReference[]{new HCLElementLazyReference<>(element, false, (ref, incomplete, fake) -> {
        Module module = getModule(ref.getElement());
        String fieldText = ILSelectFromSomethingReferenceProviderKt.getSelectFieldText(baseExpression);
        assert fieldText != null;
        return module != null ? module.getDefinedActions(ev, fieldText) : Collections.emptyList();
      })};
    }
    // TODO: get suitable resource/provider/etc
    else {
      return new PsiReference[]{new HCLElementLazyReference<>(element, false, (ref, incomplete, fake) -> {
        Module module = getModule(ref.getElement());
        String fieldText = ILSelectFromSomethingReferenceProviderKt.getSelectFieldText(baseExpression);
        assert fieldText != null;
        return module != null ? module.getDefinedResources(ev, fieldText) : Collections.emptyList();
      })};
    }
  }

  public void collectReferences(PsiElement r, String name, List<HCLElement> found, boolean fake) {
    collectReferences(r, name, found, fake, HilContainingBlockType.UNSPECIFIED);
  }

  public void collectReferences(PsiElement r,
                                String name,
                                List<HCLElement> found,
                                boolean fake,
                                HilContainingBlockType initialContextType) {
    try {
      ProgressManager.checkCanceled();
      collectReferencesInner(r, name, found, fake, initialContextType, new HashSet<>());
    }
    catch (StackOverflowError e) {
      PsiFile containingFile = r.getContainingFile();
      if (containingFile == null) throw e;
      Attachment attachment = AttachmentFactory.get().create(containingFile.getName(), containingFile.getText());
      attachment.setIncluded(false);
      throw new RuntimeExceptionWithAttachments(
        "collectReferencesInner stack-overflow for " + name + " in " + r.getText(), e, attachment);
    }
  }

  private void collectReferencesInner(PsiElement r,
                                      String name,
                                      List<HCLElement> found,
                                      boolean fake,
                                      Set<PsiElement> visited) {
    collectReferencesInner(r, name, found, fake, HilContainingBlockType.UNSPECIFIED, visited);
  }

  private void collectReferencesInner(PsiElement r,
                                      String name,
                                      List<HCLElement> found,
                                      boolean fake,
                                      HilContainingBlockType initialContextType,
                                      Set<PsiElement> visited) {
    if (!visited.add(r)) return;
    if (r instanceof HCLIdentifier identifier) {
      PsiElement p = identifier.getParent();
      if (p instanceof HCLForIntro forIntro) {
        // Resolve container we're iterating on
        resolveForEachValueInner(forIntro.getContainer(), name, found, fake, PsiTreeUtil.getParentOfType(forIntro, HCLBlock.class), visited);
      }
    }
    else if (r instanceof HCLObject object) {
      HCLProperty property = object.findProperty(name);
      List<HCLBlock> blocks = filterBlocksByNameElement(object.getBlockList(), name);
      if (property != null) {
        found.add(property);
      }
      else if (!blocks.isEmpty()) {
        found.addAll(blocks);
      }
    }
    else if (r instanceof HCLBlock block) {
      HCLObject object = block.getObject();
      HCLProperty property = object != null ? object.findProperty(name) : null;
      List<HCLBlock> blocks = object != null ? filterBlocksByNameElement(object.getBlockList(), name) : Collections.emptyList();
      String fqn = HCLQualifiedNameProvider.getQualifiedModelName(block);
      if (Application.get().getInstance(TypeModelProvider.class).getIgnoredReferences().contains(fqn)) {
        if (fake) found.add(new FakeHCLProperty(name, block));
      }
      else if (isResourceReferencedFromImportBlock(block, initialContextType, name)) {
        found.add(block);
      }
      else if (TfPsiPatterns.ModuleRootBlock.accepts(block)) {
        // TODO: Move this special TerraformPatters supports somewhere else
        Module module = Module.getAsModuleBlock(block);
        if (module == null) {
          // Resolve everything
          if (fake) {
            found.add(new FakeHCLProperty(name, block));
          }
        }
        else {
          List<HCLBlock> suitableResolveTargets = new ArrayList<>();
          switch (initialContextType) {
            case IMPORT_OR_MOVED_BLOCK -> {
              for (HCLBlock it : module.getDefinedResources()) {
                if (Objects.equals(HILImportBlockUtilsKt.getResourceType(it), name)) suitableResolveTargets.add(it);
              }
            }
            case UNSPECIFIED -> {
              for (HCLBlock it : module.getDefinedOutputs()) {
                if (Objects.equals(it.getName(), name)) suitableResolveTargets.add(it);
              }
            }
          }
          if (!suitableResolveTargets.isEmpty()) {
            found.addAll(suitableResolveTargets);
          }
        }
      }
      else if (TfPsiPatterns.VariableRootBlock.accepts(block)) {
        Variable variable = new Variable(block);
        int prev = found.size();
        HCLExpression defaultValue = variable.getDefault();
        if (defaultValue instanceof HCLObject defaultObject) {
          collectReferencesInner(defaultObject, name, found, fake, visited);
        }
        else if (defaultValue instanceof HCLArray defaultArray) {
          for (HCLExpression it : defaultArray.getElements()) {
            if (it instanceof HCLObject o) {
              collectReferencesInner(o, name, found, fake, visited);
            }
          }
        }
        if (prev == found.size()) {
          HCLElement inType = resolveInType(variable.getType(), block, name);
          if (inType != null) {
            found.add(inType);
          }
          else if (fake) {
            found.add(new FakeHCLProperty(name, block, true));
          }
        }
      }
      else if (TfPsiPatterns.DynamicBlock.accepts(block)) {
        // Moved to DynamicBlockVariableReferenceProvider.DynamicValueReference
        return;
      }
      else if (TfPsiPatterns.OutputRootBlock.accepts(block)) {
        // Probably reference to module output
        // If it's resource provide it's properties
        HCLProperty valueProperty = object != null ? object.findProperty("value") : null;
        HCLExpression value = valueProperty != null ? valueProperty.getValue() : null;
        if (value == null) {
          if (fake) found.add(new FakeHCLProperty(name, block));
        }
        else if (value instanceof HCLObject valueObject) {
          collectReferencesInner(valueObject, name, found, fake, visited);
        }
        else if (value instanceof HCLArray valueArray) {
          for (HCLExpression it : valueArray.getElements()) {
            if (it instanceof HCLObject o) {
              collectReferencesInner(o, name, found, fake, visited);
            }
          }
        }
        else {
          for (PsiReference ref : HCLPsiUtil.getReferencesSelectAware(value)) {
            for (PsiElement resolved : ILSelectFromSomethingReferenceProviderKt.resolve(ref, false, fake)) {
              collectReferencesInner(resolved, name, found, fake, visited);
            }
          }
        }
      }
      else if (property != null) {
        found.add(property);
      }
      else if (!blocks.isEmpty()) {
        found.addAll(blocks);
      }
      else {
        if (fqn != null) {
          PropertyOrBlockType type = TypeModelProvider.getModel(block).getByFQN(fqn, block);
          if (type instanceof BlockType blockType && blockType.getComputed()) {
            found.add(new FakeHCLProperty(name, block));
            return;
          }
        }
        if (fake) {
          Map<String, PropertyOrBlockType> properties = TfModelHelper.getBlockProperties(block);
          addBlockProperty(properties, name, block, found);
        }
      }
    }
    else if (r instanceof FakeTypeProperty fakeTypeProperty) {
      HCLElement inType = resolveInType(fakeTypeProperty.getType(), fakeTypeProperty, name);
      if (inType != null) {
        found.add(inType);
      }
      else if (fake) {
        found.add(new FakeHCLProperty(name, fakeTypeProperty, true));
      }
    }
    else if (r instanceof HCLProperty hclProperty) {
      if (hclProperty instanceof FakeHCLProperty fakeProperty) {
        if (fake) {
          if (fakeProperty.getDynamic()) {
            found.add(new FakeHCLProperty(name, fakeProperty, true));
            return;
          }
          String fqn = HCLQualifiedNameProvider.getQualifiedModelName(fakeProperty);
          if (fqn != null) {
            PropertyOrBlockType type = TypeModelProvider.getModel(fakeProperty).getByFQN(fqn, fakeProperty);
            if (type != null && type.getComputed()) {
              if (type instanceof BlockType blockType) {
                addBlockProperty(blockType.getProperties(), name, fakeProperty, found, true);
                return;
              }
              if (type instanceof PropertyType propertyType) {
                HclType propType = propertyType.getType();
                if (propType == Types.Any) {
                  found.add(new FakeHCLProperty(name, fakeProperty));
                }
                else if (propType instanceof MapType) {
                  found.add(new FakeHCLProperty(name, fakeProperty));
                }
                // TODO add inner type to FakeHCLProperty
                else if (propType instanceof ObjectType) {
                  found.add(new FakeHCLProperty(name, fakeProperty));
                }
                return;
              }
            }
          }
          if (Application.get().getInstance(TypeModelProvider.class).getIgnoredReferences().contains(fqn)) {
            found.add(new FakeHCLProperty(name, fakeProperty));
          }
        }
      }
      else if (hclProperty.getParent() instanceof HCLObject && isInsideLocalsRootBlock(hclProperty.getParent())) {
        HCLExpression value = hclProperty.getValue();
        if (value instanceof HCLObject) {
          collectReferencesInner(value, name, found, fake, visited);
        }
        else if (value instanceof HCLArray) {
          collectReferencesInner(value, name, found, fake, visited);
        }
        else if (value instanceof HCLForArrayExpression forArray) {
          collectReferencesInner(forArray.getExpression(), name, found, fake, visited);
        }
        else if (value != null && Objects.equals(hclProperty.getName(), name)) {
          found.add(hclProperty);
        }
        else if (value != null && isVariableReference(value)) {
          resolveForEachValueInner(value, name, found, fake, null, visited);
        }
      }
      else {
        HCLExpression value = hclProperty.getValue();
        if (value instanceof HCLObject valueObject) {
          HCLProperty property = valueObject.findProperty(name);
          if (property != null) {
            found.add(property);
            return;
          }
          if (fake) {
            String fqn = HCLQualifiedNameProvider.getQualifiedModelName(hclProperty);
            PropertyOrBlockType type = fqn != null ? TypeModelProvider.getModel(hclProperty).getByFQN(fqn, hclProperty) : null;
            if (type instanceof BlockType blockType) {
              // It's actually an incorrectly defined block, e.g. 'test = {}' instead of 'test {}'
              Map<String, PropertyOrBlockType> properties = blockType.getProperties();
              addBlockProperty(properties, name, hclProperty, found);
            }
          }
        }
      }
    }
    else if (r instanceof HCLArray array) {
      for (HCLExpression it : array.getElements()) {
        if (it instanceof HCLObject) {
          collectReferencesInner(it, name, found, fake, visited);
        }
        else if (it instanceof HCLSelectExpression) {
          for (PsiReference ref : HCLPsiUtil.getReferencesSelectAware(it)) {
            for (PsiElement resolved : ILSelectFromSomethingReferenceProviderKt.resolve(ref, false, fake)) {
              collectReferencesInner(resolved, name, found, fake, visited);
            }
          }
        }
      }
    }
  }

  // r.parent.parents(false).any { TfPsiPatterns.LocalsRootBlock.accepts(it) }
  private static boolean isInsideLocalsRootBlock(PsiElement element) {
    PsiElement current = element.getParent();
    while (current != null) {
      if (TfPsiPatterns.LocalsRootBlock.accepts(current)) return true;
      if (current instanceof PsiFile) break;
      current = current.getParent();
    }
    return false;
  }

  private static List<HCLBlock> filterBlocksByNameElement(List<HCLBlock> blockList, String name) {
    List<HCLBlock> result = new ArrayList<>();
    for (HCLBlock block : blockList) {
      for (HCLElement element : block.getNameElements()) {
        if (Objects.equals(element.getName(), name)) {
          result.add(block);
          break;
        }
      }
    }
    return result;
  }

  private boolean isResourceReferencedFromImportBlock(PsiElement maybeHclBlock,
                                                      HilContainingBlockType initialContextType,
                                                      String resolvableSegmentName) {
    return maybeHclBlock instanceof HCLBlock hclBlock
           && TfPsiPatterns.ResourceRootBlock.accepts(hclBlock)
           && initialContextType == HilContainingBlockType.IMPORT_OR_MOVED_BLOCK
           && Objects.equals(HILImportBlockUtilsKt.getResourceName(hclBlock), resolvableSegmentName);
  }

  private static @Nullable HCLElement resolveInType(@Nullable HclType type, PsiElement context, String name) {
    // TODO: Use not FakeProperty but actual PSI element from Type declaration
    if (type instanceof ObjectType objectType) {
      Map<String, @Nullable HclType> elements = objectType.getElements();
      HclType elementType = elements != null ? elements.get(name) : null;
      return elementType != null ? new FakeTypeProperty(name, context, elementType, true) : null;
    }
    else if (type instanceof TupleType tupleType) {
      for (HclType it : tupleType.getElements()) {
        if (it instanceof ObjectType objectType) {
          Map<String, @Nullable HclType> elements = objectType.getElements();
          HclType elementType = elements != null ? elements.get(name) : null;
          if (elementType != null) {
            return new FakeTypeProperty(name, context, elementType, true);
          }
        }
      }
      return null;
    }
    else if (type instanceof ContainerType<?> containerType) {
      if (containerType.getElements() instanceof ObjectType objectType) {
        Map<String, @Nullable HclType> elements = objectType.getElements();
        HclType elementType = elements != null ? elements.get(name) : null;
        return elementType != null ? new FakeTypeProperty(name, context, elementType, true) : null;
      }
      else {
        return null;
      }
    }
    return null;
  }

  public void resolveForEachValueInner(@Nullable HCLExpression value,
                                       String name,
                                       List<HCLElement> found,
                                       boolean fake,
                                       @Nullable HCLBlock block,
                                       Set<PsiElement> visited) {
    if (value == null) {
      return;
    }
    else if (value instanceof HCLForArrayExpression forArray) {
      if (forArray.getExpression() instanceof HCLObject object) {
        collectReferencesInner(object, name, found, fake, visited);
      }
    }
    else if (value instanceof HCLForObjectExpression forObject && forObject.getValue() instanceof HCLObject) {
      collectReferencesInner(forObject.getValue(), name, found, fake, visited);
    }
    else if (value instanceof HCLArray) {
      collectReferencesInner(value, name, found, fake, visited);
    }
    else if (value instanceof HCLMethodCallExpression) {
      if (fake && block != null) found.add(new FakeHCLProperty(name, block));
    }
    else if (value instanceof HCLObject object) {
      for (HCLProperty property : object.getPropertyList()) {
        HCLExpression propertyValue = property.getValue();
        if (propertyValue != null) {
          collectReferencesInner(propertyValue, name, found, fake, visited);
        }
      }
    }
    else if (isVariableReference(value)) {
      for (PsiReference ref : HCLPsiUtil.getReferencesSelectAware(value)) {
        for (PsiElement resolved : ILSelectFromSomethingReferenceProviderKt.resolve(ref, false, fake)) {
          if (resolved instanceof HCLBlock resolvedBlock && TfPsiPatterns.VariableRootBlock.accepts(resolvedBlock)) {
            resolveVariableElementFromIterable(resolvedBlock, name, found, fake, visited);
          }
        }
      }
    }
    else {
      // e.g. 'local.name' reference or something else
      collectReferenceFromForEachValue(value, name, found, fake, visited);
    }
  }

  /**
   * 'var.name' or 'var.name[0]'
   */
  private static boolean isVariableReference(HCLExpression value) {
    PsiElement expr = value;
    if (expr instanceof IndexSelectExpression<?> && expr.getParent() instanceof SelectExpression<?>) {
      expr = expr.getParent();
    }
    if (!(expr instanceof SelectExpression<?> select)) return false;
    if (!(select.getField() instanceof Identifier)) return false;
    BaseExpression from = select.getFrom();
    return from instanceof Identifier fromIdentifier && "var".equals(fromIdentifier.getName());
  }

  private void resolveVariableElementFromIterable(HCLBlock block,
                                                  String name,
                                                  List<HCLElement> found,
                                                  boolean fake,
                                                  Set<PsiElement> visited) {
    Variable variable = new Variable(block);
    HCLExpression defaultMap = variable.getDefault();
    if (defaultMap instanceof HCLObject defaultObject) {
      for (HCLProperty it : defaultObject.getPropertyList()) {
        collectReferencesInner(it, name, found, fake, visited);
      }
      for (HCLBlock it : defaultObject.getBlockList()) {
        collectReferencesInner(it, name, found, fake, visited);
      }
    }
    else if (defaultMap instanceof HCLArray) {
      collectReferencesInner(defaultMap, name, found, fake, visited);
    }
    HCLElement inType = resolveInType(variable.getType(), block, name);
    if (inType != null) found.add(inType);
  }

  private void collectReferenceFromForEachValue(PsiElement p,
                                                String name,
                                                List<HCLElement> found,
                                                boolean fake,
                                                Set<PsiElement> visited) {
    for (PsiReference ref : HCLPsiUtil.getReferencesSelectAware(p)) {
      for (PsiElement resolved : ILSelectFromSomethingReferenceProviderKt.resolve(ref, false, fake)) {
        HCLElement value = getValueContainer(resolved, fake, new HashSet<>());
        if (value instanceof HCLObject valueObject) {
          for (HCLProperty it : valueObject.getPropertyList()) {
            collectReferencesInner(it, name, found, fake, visited);
          }
          for (HCLBlock it : valueObject.getBlockList()) {
            collectReferencesInner(it, name, found, fake, visited);
          }
        }
        else if (value instanceof HCLArray) {
          collectReferencesInner(value, name, found, fake, visited);
        }
        else {
          collectReferencesInner(resolved, name, found, fake, visited);
        }
      }
    }
  }

  private @Nullable HCLElement getValueContainer(PsiElement r, boolean fake, Set<PsiElement> handled) {
    if (!handled.add(r)) return null;
    if (r instanceof HCLIdentifier identifier) {
      PsiElement p = identifier.getParent();
      if (p instanceof HCLForIntro forIntro) {
        // Resolve container we're iterating on
        for (PsiReference ref : HCLPsiUtil.getReferencesSelectAware(forIntro.getContainer())) {
          for (PsiElement resolved : ILSelectFromSomethingReferenceProviderKt.resolve(ref, false, fake)) {
            HCLElement container = getValueContainer(resolved, fake, handled);
            if (container != null) return container;
          }
        }
        return null;
      }
    }
    else if (r instanceof HCLBlock block) {
      if (TfPsiPatterns.VariableRootBlock.accepts(block)) {
        return block;
      }
      return null;
    }
    else if (r instanceof HCLProperty property) {
      if (property instanceof FakeHCLProperty) {
        return null;
      }
      return property.getValue() instanceof HCLContainer container ? container : null;
    }
    else if (r instanceof HCLObject object) {
      return object;
    }
    else if (r instanceof HCLArray array) {
      return array;
    }
    return null;
  }

  private static void addBlockProperty(Map<String, PropertyOrBlockType> properties,
                                       String name,
                                       PsiElement r,
                                       Collection<HCLElement> found) {
    addBlockProperty(properties, name, r, found, false);
  }

  private static void addBlockProperty(Map<String, PropertyOrBlockType> properties,
                                       String name,
                                       PsiElement r,
                                       Collection<HCLElement> found,
                                       boolean addFake) {
    if (properties.containsKey(name)) {
      PropertyOrBlockType propertyOrBlockType = properties.get(name);
      boolean isAny = propertyOrBlockType instanceof PropertyType propertyType && propertyType.getType() == Types.Any;
      found.add(new FakeHCLProperty(name, r, isAny));
    }
    else if (properties.containsKey(Constants.HAS_DYNAMIC_ATTRIBUTES)) {
      found.add(new FakeHCLProperty(name, r, true));
    }
    else if (addFake) {
      found.add(new FakeHCLProperty(name, r));
    }
  }
}
