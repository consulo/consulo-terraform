// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.psi;

import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.LocalQuickFixProvider;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceBase;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.util.ProcessingContext;
import consulo.util.lang.Pair;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtilKt;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.SelectExpression;
import org.intellij.terraform.hil.codeinsight.AddVariableFix;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ILSelectFromScopeReferenceProvider extends PsiReferenceProvider {
  public static final ILSelectFromScopeReferenceProvider INSTANCE = new ILSelectFromScopeReferenceProvider();

  private ILSelectFromScopeReferenceProvider() {
  }

  @Override
  public PsiReference[] getReferencesByElement(PsiElement element, ProcessingContext context) {
    return getReferencesByElement(element);
  }

  private PsiReference[] getReferencesByElement(PsiElement element) {
    if (!(element instanceof Identifier identifier)) return PsiReference.EMPTY_ARRAY;
    HCLElement host = ILExpressionBaseKt.getHCLHost(identifier);
    if (host == null) return PsiReference.EMPTY_ARRAY;

    if (!(element.getParent() instanceof SelectExpression<?> parent)) return PsiReference.EMPTY_ARRAY;
    if (!(parent.getFrom() instanceof Identifier from)) return PsiReference.EMPTY_ARRAY;

    if (from == element) return PsiReference.EMPTY_ARRAY;
    String fromName = from.getName();
    if (fromName == null) return PsiReference.EMPTY_ARRAY;
    return switch (fromName) {
      case Constants.HCL_VAR_IDENTIFIER -> new PsiReference[]{new VariableReference(identifier)};
      case Constants.HCL_SELF_IDENTIFIER -> new PsiReference[]{new SelfResourceReference(identifier)};
      case Constants.HCL_PATH_IDENTIFIER -> {
        // TODO: Resolve 'cwd' and 'root' paths
        if (Constants.HCL_MODULE_IDENTIFIER.equals(identifier.getName())) {
          PsiFile file = Objects.requireNonNull(host.getContainingFile()).getOriginalFile();
          PsiDirectory directory = file.getContainingDirectory();
          yield new PsiReference[]{new PsiReferenceBase.Immediate<>(element, true, directory != null ? directory : file)};
        }
        else {
          yield PsiReference.EMPTY_ARRAY;
        }
      }
      case Constants.HCL_MODULE_IDENTIFIER -> new PsiReference[]{new ModuleReference(identifier)};
      case Constants.HCL_LOCAL_IDENTIFIER -> new PsiReference[]{new LocalVariableReference(identifier)};
      default -> PsiReference.EMPTY_ARRAY;
    };
  }

  private static @Nullable Module getModule(Identifier element) {
    HCLElement host = ILExpressionBaseKt.getHCLHost(element);
    return host != null ? ExtensionsKt.getTerraformModule(host) : null;
  }

  public static class VariableReference extends HCLElementLazyReference<Identifier> implements LocalQuickFixProvider {
    public VariableReference(Identifier element) {
      super(element, false, (ref, incomplete, fake) -> {
        String name = ref.getElement().getName();
        if (name == null) return Collections.emptyList();
        Module module = getModule(ref.getElement());
        if (module == null) return Collections.emptyList();
        List<HCLBlock> result = new ArrayList<>();
        for (Variable variable : module.findVariables(name)) {
          result.add(variable.getDeclaration());
        }
        return result;
      });
    }

    @Override
    public LocalQuickFix[] getQuickFixes() {
      return new LocalQuickFix[]{new AddVariableFix(this.getElement())};
    }

    @Override
    public String toString() {
      return "Variable Ref: " + super.toString();
    }
  }

  public static class SelfResourceReference extends HCLElementLazyReferenceBase<Identifier> {
    public SelfResourceReference(Identifier element) {
      super(element, false);
    }

    @Override
    public List<HCLElement> resolve(boolean incompleteCode, boolean includeFake) {
      String name = this.getElement().getName();
      if (name == null) return Collections.emptyList();
      HCLBlock resource = HCLPsiUtilKt.getHclBlockForSelfContext(this.getElement());
      if (resource == null) return Collections.emptyList();

      HCLObject object = resource.getObject();
      HCLProperty prop = object != null ? object.findProperty(name) : null;
      if (prop != null) return List.of(prop);
      if (object != null) {
        List<HCLElement> blocks = new ArrayList<>();
        for (HCLBlock block : object.getBlockList()) {
          if (Objects.equals(block.getName(), name)) blocks.add(block);
        }
        if (!blocks.isEmpty()) return blocks;
      }

      if (includeFake) {
        Map<String, PropertyOrBlockType> properties = TfModelHelper.getResourceProperties(resource);
        if (properties.containsKey(name)) {
          return List.of(new FakeHCLProperty(name, resource));
        }
      }
      return Collections.emptyList();
    }
  }

  public static class ModuleReference extends HCLElementLazyReference<Identifier> {
    public ModuleReference(Identifier element) {
      super(element, false, (ref, incomplete, fake) -> {
        String name = ref.getElement().getName();
        if (name == null) return Collections.emptyList();
        Module module = getModule(ref.getElement());
        if (module == null) return Collections.emptyList();
        return module.getDefinedModules(name);
      });
    }
  }

  public static class LocalVariableReference extends HCLElementLazyReference<Identifier> {
    public LocalVariableReference(Identifier element) {
      super(element, false, (ref, incomplete, fake) -> {
        String name = ref.getElement().getName();
        if (name == null) return Collections.emptyList();
        Module module = getModule(ref.getElement());
        if (module == null) return Collections.emptyList();
        Pair<String, HCLProperty> local = module.findLocal(name);
        if (local == null) return Collections.emptyList();
        return List.of(local.getSecond());
      });
    }
  }
}
