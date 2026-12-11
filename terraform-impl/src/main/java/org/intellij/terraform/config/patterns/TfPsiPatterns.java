// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.patterns;

import consulo.language.pattern.ElementPattern;
import consulo.language.pattern.ElementPatternCondition;
import consulo.language.pattern.PatternCondition;
import consulo.language.pattern.PlatformPatterns;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.pattern.PsiFilePattern;
import consulo.language.pattern.StandardPatterns;
import consulo.language.psi.PsiElement;
import consulo.language.util.ProcessingContext;
import consulo.util.lang.ref.Ref;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.config.TerraformFileTypeKt;
import org.intellij.terraform.config.TerraformLanguage;
import org.intellij.terraform.hcl.patterns.HCLPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLForIntro;
import org.intellij.terraform.hcl.psi.HCLHeredocContent;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.jspecify.annotations.Nullable;

import java.util.Set;

import static org.intellij.terraform.config.Constants.*;
import java.util.Objects;

@SuppressWarnings("unchecked")
public final class TfPsiPatterns {
  public static final PsiFilePattern.Capture<HCLFile> TerraformFile = PlatformPatterns.psiFile(HCLFile.class)
    .withLanguage(TerraformLanguage.INSTANCE);

  public static final PsiFilePattern.Capture<HCLFile> TerraformVariablesFile = PlatformPatterns.psiFile(HCLFile.class)
    .withLanguage(TerraformLanguage.INSTANCE)
    .inVirtualFile(PlatformPatterns.virtualFile().withExtension(TerraformFileTypeKt.TFVARS_EXTENSION));

  public static final PsiFilePattern.Capture<HCLFile> TerraformConfigFile = PlatformPatterns.psiFile(HCLFile.class)
    .withLanguage(TerraformLanguage.INSTANCE)
    .andNot(TerraformVariablesFile);

  public static final PsiFilePattern.Capture<HCLFile> ConfigOverrideFile = PlatformPatterns.psiFile(HCLFile.class)
    .and(TerraformConfigFile)
    .inVirtualFile(
      PlatformPatterns.virtualFile().withName(StandardPatterns.string().with(new PatternCondition<String>("Terraform override file name") {
        @Override
        public boolean accepts(String t, ProcessingContext context) {
          String suffix = "override." + TerraformFileType.INSTANCE.getDefaultExtension();
          if (!t.endsWith(suffix)) return false;
          // previous line enforces t.length >= suffix.length
          return t.length() == suffix.length() || t.charAt(t.length() - suffix.length() - 1) == '_';
        }
      })));

  public static final PsiElementPattern.Capture<HCLBlock> RootBlock = PlatformPatterns.psiElement(HCLBlock.class)
    .withParent(TerraformConfigFile);

  public static final PsiElementPattern.Capture<HCLBlock> RootBlockForHCLFiles = PlatformPatterns.psiElement(HCLBlock.class)
    .withParent(HCLFile.class);

  public static final PsiElementPattern.Capture<HCLBlock> ModuleRootBlock = createBlockPattern(HCL_MODULE_IDENTIFIER)
    .and(RootBlock);

  public static final PsiElementPattern.Capture<HCLBlock> VariableRootBlock = createBlockPattern(HCL_VARIABLE_IDENTIFIER)
    .and(RootBlock);

  public static final PsiElementPattern.Capture<HCLBlock> OutputRootBlock = createBlockPattern(HCL_OUTPUT_IDENTIFIER)
    .and(RootBlock);

  public static final PsiElementPattern.Capture<HCLBlock> ResourceRootBlock = createBlockPattern(HCL_RESOURCE_IDENTIFIER)
    .and(RootBlock);

  public static final PsiElementPattern.Capture<HCLBlock> DataSourceRootBlock = createBlockPattern(HCL_DATASOURCE_IDENTIFIER)
    .and(RootBlock);

  public static final PsiElementPattern.Capture<HCLBlock> ProviderRootBlock = createBlockPattern(HCL_PROVIDER_IDENTIFIER)
    .withParent(TerraformConfigFile);

  public static final PsiElementPattern.Capture<HCLBlock> ProviderDefinedHclBlocks = PlatformPatterns.psiElement(HCLBlock.class)
    .and(RootBlock)
    .with(new PatternCondition<HCLBlock>("ResourceRootBlock or DataSourceRootBlock or EphemeralRootBlock") {
      @Override
      public boolean accepts(HCLBlock block, ProcessingContext context) {
        String name = UtilKt.getNameElementUnquoted(block, 0);
        return name != null && Set.of(HCL_RESOURCE_IDENTIFIER, HCL_DATASOURCE_IDENTIFIER, HCL_EPHEMERAL_IDENTIFIER).contains(name);
      }
    });

  public static final PsiElementPattern.Capture<HCLBlock> ProvisionerBlock = createBlockPattern(HCL_PROVISIONER_IDENTIFIER)
    .withSuperParent(2, ResourceRootBlock);

  public static final PsiElementPattern.Capture<HCLBlock> ResourceLifecycleBlock = createBlockPattern(HCL_LIFECYCLE_IDENTIFIER)
    .withSuperParent(2, ResourceRootBlock);

  public static final PsiElementPattern.Capture<HCLBlock> ResourceConnectionBlock = createBlockPattern(HCL_CONNECTION_IDENTIFIER)
    .withSuperParent(2, StandardPatterns.or(ResourceRootBlock, ProvisionerBlock));

  public static final PsiElementPattern.Capture<HCLBlock> ActionBlock = createBlockPattern(HCL_ACTION_IDENTIFIER).and(RootBlock);

  public static final PsiElementPattern.Capture<HCLBlock> ActionConfigBlock = createBlockPattern(HCL_CONFIG_IDENTIFIER)
    .withSuperParent(2, ActionBlock);

  public static final PsiElementPattern.Capture<HCLBlock> TerraformRootBlock = createBlockPattern(HCL_TERRAFORM_IDENTIFIER)
    .and(RootBlock);

  public static final PsiElementPattern.Capture<HCLBlock> TfRequiredProvidersBlock = createBlockPattern(HCL_TERRAFORM_REQUIRED_PROVIDERS)
    .withSuperParent(2, TerraformRootBlock);

  public static final PsiElementPattern.Capture<HCLProperty> RequiredProvidersProperty = PlatformPatterns.psiElement(HCLProperty.class)
    .withSuperParent(2, TfRequiredProvidersBlock);

  public static final PsiElementPattern.Capture<HCLProperty> RequiredProvidersSource = propertyWithName(HCL_SOURCE_IDENTIFIER)
    .withSuperParent(2, RequiredProvidersProperty);

  public static final PsiElementPattern.Capture<HCLProperty> ProviderConfigurationAliases = propertyWithName(HCL_CONFIGURATION_ALIASES)
    .withSuperParent(2, RequiredProvidersProperty);

  public static final PsiElementPattern.Capture<HCLBlock> LocalsRootBlock = createBlockPattern(HCL_LOCALS_IDENTIFIER)
    .and(RootBlock);

  public static final PsiElementPattern.Capture<HCLProperty> LocalsVariable = PlatformPatterns.psiElement(HCLProperty.class)
    .withParent(HCLObject.class)
    .withSuperParent(2, LocalsRootBlock);

  public static final PsiElementPattern.Capture<HCLBlock> Backend = createBlockPattern(HCL_BACKEND_IDENTIFIER)
    .withSuperParent(2, TerraformRootBlock);

  private static final PsiElementPattern.Capture<HCLBlock> MovedBlock = createBlockPattern(HCL_MOVED_BLOCK_IDENTIFIER)
    .and(RootBlock);

  public static final PsiElementPattern.Capture<HCLBlock> DynamicBlock;
  public static final PsiElementPattern.Capture<HCLBlock> DynamicBlockContent;

  static {
    Ref<ElementPattern<HCLBlock>> dynamicContentRef = new Ref<>();
    DynamicBlock = createBlockPattern(HCL_DYNAMIC_BLOCK_IDENTIFIER)
      .withSuperParent(2, HCLPatterns.Block)
      .inside(true, StandardPatterns.or(ResourceRootBlock, DataSourceRootBlock, ProviderRootBlock, ProvisionerBlock,
                                        new LazyInitElementPattern<>(dynamicContentRef)));
    DynamicBlockContent = createBlockPattern(HCL_DYNAMIC_BLOCK_CONTENT_IDENTIFIER)
      .withSuperParent(2, DynamicBlock);
    dynamicContentRef.set(DynamicBlockContent);
  }

  public static final PsiElementPattern.Capture<HCLProperty> DynamicLabels = propertyWithName("labels").withSuperParent(2, DynamicBlock);
  public static final PsiElementPattern.Capture<HCLProperty> DynamicBlockIterator =
    propertyWithName("iterator").withSuperParent(2, DynamicBlock);

  public static final PsiElementPattern.Capture<HCLBlock> ModuleWithEmptySource = PlatformPatterns.psiElement(HCLBlock.class)
    .and(ModuleRootBlock)
    .with(new PatternCondition<HCLBlock>("ModuleWithEmptySource") {
      @Override
      public boolean accepts(HCLBlock t, ProcessingContext context) {
        HCLObject obj = t.getObject();
        HCLProperty source = obj != null ? obj.findProperty("source") : null;
        if (source == null) return true;
        HCLExpression value = source.getValue();
        return value != null && value.getText().isEmpty();
      }
    });

  public static final PsiElementPattern.Capture<HCLProperty> PropertyUnderModuleProviders = PlatformPatterns.psiElement(HCLProperty.class)
    .withSuperParent(1, HCLPatterns.Object)
    .withSuperParent(2, PlatformPatterns.psiElement().and(HCLPatterns.PropertyOrBlock).andOr(
      propertyWithName("providers"),
      PlatformPatterns.psiElement(HCLBlock.class).with(new PatternCondition<HCLBlock>("HCLBlock(providers)") {
        @Override
        public boolean accepts(HCLBlock t, ProcessingContext context) {
          return t.getNameElements().length == 1 && "providers".equals(t.getName());
        }
      })))
    .withSuperParent(3, HCLPatterns.Object)
    .withSuperParent(4, ModuleRootBlock);

  public static final PsiElementPattern.Capture<HCLIdentifier> ForVariable = PlatformPatterns.psiElement(HCLIdentifier.class)
    .withParent(HCLForIntro.class)
    .with(new PatternCondition<HCLIdentifier>("ForVariable") {
      @Override
      public boolean accepts(HCLIdentifier t, ProcessingContext context) {
        if (!(t.getParent() instanceof HCLForIntro intro)) return false;
        return t == intro.getVar1() || t == intro.getVar2();
      }
    });

  public static final PsiElementPattern.Capture<HCLProperty> ResourceProviderProperty = propertyWithName("provider")
    .withParent(HCLObject.class)
    .withSuperParent(2, StandardPatterns.or(ResourceRootBlock, DataSourceRootBlock));

  public static final PsiElementPattern.Capture<HCLBlock> VariableValidationBlock = createBlockPattern(HCL_VALIDATION_IDENTIFIER)
    .withSuperParent(2, VariableRootBlock);

  public static final PsiElementPattern.Capture<HCLHeredocContent> HeredocInVariableExceptValidation =
    PlatformPatterns.psiElement(HCLHeredocContent.class)
      .inside(true, VariableRootBlock)
      .andNot(PlatformPatterns.psiElement().inside(true, VariableValidationBlock));

  public static final PsiElementPattern.Capture<HCLStringLiteral> StringLiteralInVariableExceptValidation =
    PlatformPatterns.psiElement(HCLStringLiteral.class)
      .inside(true, VariableRootBlock)
      .andNot(PlatformPatterns.psiElement().inside(true, VariableValidationBlock));

  public static final PsiElementPattern.Capture<HCLProperty> DependsOnPattern = propertyWithName(HCL_DEPENDS_ON_IDENTIFIER)
    .withSuperParent(1, HCLObject.class)
    .withSuperParent(2, StandardPatterns.or(ResourceRootBlock, DataSourceRootBlock, ModuleRootBlock, OutputRootBlock));

  public static final PsiElementPattern.Capture<HCLProperty> FromPropertyInMovedBlock = propertyWithName("from")
    .withSuperParent(1, HCLObject.class)
    .withSuperParent(2, MovedBlock);

  public static final PsiElementPattern.Capture<HCLProperty> LocalProperty = PlatformPatterns.psiElement(HCLProperty.class)
    .withSuperParent(1, HCLObject.class)
    .withSuperParent(2, LocalsRootBlock);

  public static final PsiElementPattern.Capture<HCLProperty> DescriptionProperty = propertyWithName("description");

  public static PsiElementPattern.Capture<HCLBlock> createBlockPattern(String type) {
    return PlatformPatterns.psiElement(HCLBlock.class)
      .with(new PatternCondition<HCLBlock>("HCLBlock(" + type + ")") {
        @Override
        public boolean accepts(HCLBlock t, ProcessingContext context) {
          return type.equals(UtilKt.getNameElementUnquoted(t, 0));
        }
      });
  }

  public static PsiElementPattern.Capture<HCLProperty> propertyWithName(String name) {
    return PlatformPatterns.psiElement(HCLProperty.class).with(new PatternCondition<HCLProperty>("HCLProperty(" + name + ")") {
      @Override
      public boolean accepts(HCLProperty t, ProcessingContext context) {
        return name.equals(t.getName());
      }
    });
  }

  private static final class LazyInitElementPattern<T> implements ElementPattern<T> {
    private final Ref<ElementPattern<T>> delegate;

    private LazyInitElementPattern(Ref<ElementPattern<T>> delegate) {
      this.delegate = delegate;
    }

    @Override
    public boolean accepts(@Nullable Object o) {
      return Objects.requireNonNull(delegate.get()).accepts(o);
    }

    @Override
    public boolean accepts(@Nullable Object o, ProcessingContext context) {
      return Objects.requireNonNull(delegate.get()).accepts(o, context);
    }

    @Override
    public ElementPatternCondition<T> getCondition() {
      return Objects.requireNonNull(delegate.get()).getCondition();
    }
  }

  private TfPsiPatterns() {
  }
}
