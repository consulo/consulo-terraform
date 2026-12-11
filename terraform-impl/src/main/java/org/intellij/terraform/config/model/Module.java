// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import consulo.application.Application;
import consulo.application.progress.EmptyProgressIndicator;
import consulo.application.progress.ProgressManager;
import consulo.application.util.CachedValueProvider;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileSystemItem;
import consulo.language.psi.resolve.PsiElementProcessor;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.scope.GlobalSearchScopesCore;
import consulo.language.psi.search.PsiSearchHelper;
import consulo.language.psi.util.LanguageCachedValueUtil;
import consulo.logging.Logger;
import consulo.logging.attachment.AttachmentFactory;
import consulo.module.content.ProjectFileIndex;
import consulo.util.collection.ContainerUtil;
import consulo.util.lang.Pair;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.config.TerraformLanguage;
import org.intellij.terraform.config.model.version.MalformedConstraintException;
import org.intellij.terraform.config.model.version.VersionConstraint;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.*;
import org.intellij.terraform.hcl.psi.common.LiteralExpression;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.intellij.terraform.config.Constants.*;

public class Module {
  private static final Logger LOG = Logger.getInstance(Module.class);

  private final PsiFileSystemItem moduleRoot;

  private Module(PsiFileSystemItem moduleRoot) {
    this.moduleRoot = moduleRoot;
  }

  public PsiFileSystemItem getModuleRoot() {
    return moduleRoot;
  }

  public static Module getModule(PsiFile file) {
    PsiDirectory directory = file.getContainingDirectory();
    if (directory == null) {
      // File only in-memory, assume as only file in module
      return new Module((HCLFile)file);
    }
    else {
      return getModule(directory);
    }
  }

  public static Module getModule(PsiDirectory directory) {
    VirtualFile moduleRoot = ModuleDetectionUtil.findModuleRoot(directory);
    PsiDirectory dir = moduleRoot != null ? directory.getManager().findDirectory(moduleRoot) : null;
    if (dir == null) {
      LOG.error("No module root for " + directory,
                AttachmentFactory.get().create("files.txt", Arrays.stream(directory.getVirtualFile().getChildren())
                  .map(VirtualFile::getName)
                  .collect(Collectors.joining("\n"))));
    }
    return new Module(dir != null ? dir : directory);
  }

  public static @Nullable Module getAsModuleBlock(HCLBlock moduleBlock) {
    return ModuleDetectionUtil.getAsModuleBlock(moduleBlock);
  }

  private static class CollectVariablesVisitor extends HCLElementVisitor {
    private final @Nullable String name;
    final Set<Variable> collected = ContainerUtil.newConcurrentSet();

    CollectVariablesVisitor() {
      this(null);
    }

    CollectVariablesVisitor(@Nullable String name) {
      this.name = name;
    }

    @Override
    public void visitBlock(HCLBlock o) {
      if (!TfPsiPatterns.VariableRootBlock.accepts(o)) return;
      if (o.getObject() == null) return;
      if (name != null && !name.equals(UtilKt.getNameElementUnquoted(o, 1))) return;
      collected.add(new Variable(o));
    }
  }

  private static class CollectLocalsVisitor extends HCLElementVisitor {
    private final @Nullable String name;
    final Set<Pair<String, HCLProperty>> collected = new LinkedHashSet<>();

    CollectLocalsVisitor() {
      this(null);
    }

    CollectLocalsVisitor(@Nullable String name) {
      this.name = name;
    }

    @Override
    public void visitBlock(HCLBlock o) {
      if (!TfPsiPatterns.LocalsRootBlock.accepts(o)) return;

      HCLObject obj = o.getObject();
      if (obj == null) return;

      if (name != null) {
        HCLProperty prop = obj.findProperty(name);
        if (prop == null) return;
        collected.add(Pair.create(prop.getName(), prop));
        return;
      }

      for (HCLProperty property : obj.getPropertyList()) {
        collected.add(Pair.create(property.getName(), property));
      }
    }
  }

  private static class IsHCL2SupportedCachedValueProvider implements CachedValueProvider<Boolean> {
    private final Module module;

    IsHCL2SupportedCachedValueProvider(Module module) {
      this.module = module;
    }

    @Override
    public Result<Boolean> compute() {
      List<String> tfVersions = module.getTerraformRequiredVersion();
      if (!tfVersions.isEmpty()) {
        VersionConstraint constraint;
        try {
          constraint = VersionConstraint.parse(">=0.12");
        }
        catch (MalformedConstraintException e) {
          throw new IllegalStateException(e);
        }
        for (String version : tfVersions) {
          VersionConstraint c = ModuleDetectionUtil.getVersionConstraint(version, false);
          if (c != null) {
            constraint = VersionConstraint.intersect(constraint, c);
          }
        }
        if (constraint.isEmpty()) {
          // Older than Terraform 0.12, should not suggest conversion
          return Result.create(false, module.moduleRoot);
        }
      }
      return Result.create(true, module.moduleRoot);
    }
  }

  public List<Variable> getAllVariables() {
    Set<Variable> collected = ContainerUtil.newConcurrentSet();
    processAllFilesWithVariables(it -> {
      collected.addAll(getAllVariablesDeclaredInFile(it));
      return true;
    });
    return new ArrayList<>(collected);
  }

  /**
   * @deprecated There may be declaration duplicates, use {@link #findVariables(String)}
   */
  @Deprecated
  public @Nullable Variable findVariable(String name) {
    CollectVariablesVisitor visitor = new CollectVariablesVisitor(name);
    process(file -> {
      file.acceptChildren(visitor);
      return visitor.collected.isEmpty();
    });
    return visitor.collected.isEmpty() ? null : visitor.collected.iterator().next();
  }

  public List<Variable> findVariables(String name) {
    Set<Variable> collected = ContainerUtil.newConcurrentSet();
    processAllFilesWithVariables(file -> {
      for (Variable variable : getAllVariablesDeclaredInFile(file)) {
        if (variable.getName().equals(name)) collected.add(variable);
      }
      return true;
    });
    return new ArrayList<>(collected);
  }

  private @Nullable GlobalSearchScope getModuleSearchScope() {
    VirtualFile moduleRootVf = moduleRoot.getVirtualFile();
    if (moduleRootVf == null) return null;
    return GlobalSearchScopesCore.directoryScope(moduleRoot.getProject(), moduleRootVf, false);
  }

  public GlobalSearchScope getTerraformModuleScope() {
    GlobalSearchScope searchScope = getModuleSearchScope();
    if (searchScope == null) searchScope = GlobalSearchScope.projectScope(moduleRoot.getProject());

    return ModuleKt.restrictToTerraformFiles(searchScope, moduleRoot.getProject());
  }

  private static <T> T withGuaranteedProgressIndicator(Supplier<T> action) {
    if (Application.get().isDispatchThread() || ProgressManager.getInstance().hasProgressIndicator()) {
      return action.get();
    }
    return ProgressManager.getInstance().runProcess(action, new EmptyProgressIndicator());
  }

  private boolean processAllFilesWithVariables(Predicate<PsiFile> processor) {
    GlobalSearchScope terraformScope = getTerraformModuleScope();

    return withGuaranteedProgressIndicator(() -> {
      if (!PsiSearchHelper.getInstance(moduleRoot.getProject()).processAllFilesWithWord("variable", terraformScope, processor, true)) {
        return false;
      }

      // also process all unindexed files in the same dir IJPL-148978
      ProjectFileIndex fileIndex = ProjectFileIndex.getInstance(moduleRoot.getProject());
      return process(file -> {
        VirtualFile virtualFile = file.getVirtualFile();
        boolean shouldBeIndexed = virtualFile != null && (fileIndex.isInContent(virtualFile) || fileIndex.isInLibrary(virtualFile));
        if (!shouldBeIndexed) {
          return processor.test(file);
        }
        else {
          return true;
        }
      });
    });
  }

  private Collection<Variable> getAllVariablesDeclaredInFile(PsiFile psiFile) {
    return LanguageCachedValueUtil.getCachedValue(psiFile, () -> {
      CollectVariablesVisitor visitor = new CollectVariablesVisitor();
      psiFile.acceptChildren(visitor);
      return CachedValueProvider.Result.create(visitor.collected, psiFile);
    });
  }

  public List<Pair<String, HCLProperty>> getAllLocals() {
    CollectLocalsVisitor visitor = new CollectLocalsVisitor();
    process(file -> {
      file.acceptChildren(visitor);
      return true;
    });
    return new ArrayList<>(visitor.collected);
  }

  public @Nullable Pair<String, HCLProperty> findLocal(String name) {
    CollectLocalsVisitor visitor = new CollectLocalsVisitor(name);
    process(file -> {
      file.acceptChildren(visitor);
      return visitor.collected.isEmpty();
    });
    return visitor.collected.isEmpty() ? null : visitor.collected.iterator().next();
  }

  private boolean process(PsiElementProcessor<HCLFile> processor) {
    // TODO: Support json files (?)
    if (moduleRoot instanceof HCLFile hclFile) {
      if (hclFile.getLanguage() == TerraformLanguage.INSTANCE) {
        return processor.execute(hclFile);
      }
      return false;
    }
    assert moduleRoot instanceof PsiDirectory;
    return moduleRoot.processChildren(element -> {
      if (!(element instanceof HCLFile hclFile) || hclFile.getLanguage() != TerraformLanguage.INSTANCE) return true;
      return processor.execute(hclFile);
    });
  }

  public List<HCLBlock> getDefinedResources() {
    return getDefinedResources(null, null);
  }

  public List<HCLBlock> getDefinedResources(@Nullable String type) {
    return getDefinedResources(type, null);
  }

  public List<HCLBlock> getDefinedResources(@Nullable String type, @Nullable String name) {
    return getDefinedHclBlocks(HCL_RESOURCE_IDENTIFIER, 2, type, name);
  }

  private List<HCLBlock> getDefinedTerraformBlocks() {
    return getDefinedHclBlocks(HCL_TERRAFORM_IDENTIFIER, 0, null, null);
  }

  private static @Nullable HCLBlock findRequiredProvidersBlock(HCLBlock hclBlock) {
    HCLObject object = hclBlock.getObject();
    if (object == null) return null;
    for (HCLBlock block : object.getBlockList()) {
      if (block.getName().equals(HCL_TERRAFORM_REQUIRED_PROVIDERS)) return block;
    }
    return null;
  }

  public @Nullable List<HCLProperty> getDefinedRequiredProviders() {
    // `required_providers` should be only 1 in terraform module
    HCLBlock requiredProvidersBlock = null;
    for (HCLBlock block : getDefinedTerraformBlocks()) {
      requiredProvidersBlock = findRequiredProvidersBlock(block);
      if (requiredProvidersBlock != null) break;
    }
    if (requiredProvidersBlock == null) return null;

    HCLObject object = requiredProvidersBlock.getObject();
    return object != null ? object.getPropertyList() : null;
  }

  public List<HCLExpression> getConfigurationAliases() {
    List<HCLProperty> requiredProviders = getDefinedRequiredProviders();
    if (requiredProviders == null) return List.of();
    List<HCLExpression> result = new ArrayList<>();
    for (HCLProperty property : requiredProviders) {
      if (!(property.getValue() instanceof HCLObject providerObject)) continue;
      HCLProperty aliases = providerObject.findProperty(HCL_CONFIGURATION_ALIASES);
      if (aliases != null && aliases.getValue() instanceof HCLArray aliasesArray) {
        result.addAll(aliasesArray.getElements());
      }
    }
    return result;
  }

  public @Nullable HCLBlock getTerraformBlockWithProvidersOrFirst() {
    List<HCLBlock> terraformBlocks = getDefinedTerraformBlocks();

    for (HCLBlock block : terraformBlocks) {
      if (findRequiredProvidersBlock(block) != null) return block;
    }
    return terraformBlocks.isEmpty() ? null : terraformBlocks.get(0);
  }

  // numberOfArguments should be 0, 1 or 2:
  // for example, terraform {} - 0, variable "some_variable" {} - 1, data "some_provider" "name" {} - 2
  private List<HCLBlock> getDefinedHclBlocks(String identifier,
                                             int numberOfArguments,
                                             @Nullable String firstArgument,
                                             @Nullable String secondArgument) {
    List<HCLBlock> found = new ArrayList<>();

    process(file -> {
      file.acceptChildren(new HCLElementVisitor() {
        @Override
        public void visitBlock(HCLBlock block) {
          if (!identifier.equals(UtilKt.getNameElementUnquoted(block, 0))) return;
          if (numberOfArguments == 0) {
            found.add(block);
            return;
          }

          String first = UtilKt.getNameElementUnquoted(block, 1);
          if (first == null) return;
          if (firstArgument != null && !first.equals(firstArgument)) return;
          if (numberOfArguments == 1) {
            found.add(block);
          }
          else {
            String second = UtilKt.getNameElementUnquoted(block, 2);
            if (second == null) return;
            if (secondArgument == null || secondArgument.equals(second)) {
              found.add(block);
            }
          }
        }
      });
      return true;
    });

    return found;
  }

  public List<HCLBlock> getDefinedDataSources() {
    return getDefinedDataSources(null, null);
  }

  public List<HCLBlock> getDefinedDataSources(@Nullable String type) {
    return getDefinedDataSources(type, null);
  }

  public List<HCLBlock> getDefinedDataSources(@Nullable String type, @Nullable String name) {
    return getDefinedHclBlocks(HCL_DATASOURCE_IDENTIFIER, 2, type, name);
  }

  public List<HCLBlock> getDefinedActions() {
    return getDefinedActions(null, null);
  }

  public List<HCLBlock> getDefinedActions(@Nullable String type) {
    return getDefinedActions(type, null);
  }

  public List<HCLBlock> getDefinedActions(@Nullable String type, @Nullable String name) {
    return getDefinedHclBlocks(HCL_ACTION_IDENTIFIER, 2, type, name);
  }

  public List<HCLBlock> getDefinedEphemeralResources() {
    return getDefinedEphemeralResources(null, null);
  }

  public List<HCLBlock> getDefinedEphemeralResources(@Nullable String type) {
    return getDefinedEphemeralResources(type, null);
  }

  public List<HCLBlock> getDefinedEphemeralResources(@Nullable String type, @Nullable String name) {
    return getDefinedHclBlocks(HCL_EPHEMERAL_IDENTIFIER, 2, type, name);
  }

  // search is either 'type' or 'type.alias'
  public List<HCLBlock> findProviders(String search) {
    String[] split = search.split("\\.", -1);
    String type = split[0];
    String alias = split.length > 1 ? split[1] : null;
    List<HCLBlock> found = new ArrayList<>();
    process(file -> {
      file.acceptChildren(new HCLElementVisitor() {
        @Override
        public void visitBlock(HCLBlock o) {
          if (!HCL_PROVIDER_IDENTIFIER.equals(UtilKt.getNameElementUnquoted(o, 0))) return;
          String tp = UtilKt.getNameElementUnquoted(o, 1);
          if (tp == null) return;
          HCLObject object = o.getObject();
          HCLProperty aliasProperty = object != null ? object.findProperty("alias") : null;
          HCLExpression value = aliasProperty != null ? aliasProperty.getValue() : null;
          String als;
          if (value instanceof HCLStringLiteral literal) {
            als = literal.getValue();
          }
          else if (value instanceof HCLIdentifier identifier) {
            als = identifier.getId();
          }
          else {
            als = null;
          }
          if (alias == null && als == null) {
            if (type.equals(tp)) found.add(o);
          }
          else {
            if (Objects.equals(alias, als)) found.add(o);
          }
        }
      });
      return true;
    });
    return found;
  }

  public List<Pair<HCLBlock, String>> getDefinedProviders() {
    List<Pair<HCLBlock, String>> found = new ArrayList<>();
    process(file -> {
      file.acceptChildren(new HCLElementVisitor() {
        @Override
        public void visitBlock(HCLBlock o) {
          if (!HCL_PROVIDER_IDENTIFIER.equals(UtilKt.getNameElementUnquoted(o, 0))) return;
          String fqn = ExtensionsKt.getProviderFQName(o);
          if (fqn == null) return;
          found.add(Pair.create(o, fqn));
        }
      });
      return true;
    });
    return found;
  }

  public List<String> getProviderReferenceNames() {
    LinkedHashSet<String> result = new LinkedHashSet<>();
    for (Pair<HCLBlock, String> provider : getDefinedProviders()) {
      result.add(provider.second);
    }
    for (HCLExpression alias : getConfigurationAliases()) {
      String name = ExtensionsKt.toAliasProviderName(alias);
      if (name != null) result.add(name);
    }
    return new ArrayList<>(result);
  }

  public List<HCLElement> getProviderDeclarations() {
    List<HCLElement> providers = new ArrayList<>();
    for (Pair<HCLBlock, String> provider : getDefinedProviders()) {
      providers.add(provider.first);
    }
    providers.addAll(getConfigurationAliases());
    return providers;
  }

  public List<HCLElement> findProviderDeclarations(String search) {
    List<HCLElement> providers = new ArrayList<>(findProviders(search));
    for (HCLExpression alias : getConfigurationAliases()) {
      if (search.equals(ExtensionsKt.toAliasProviderName(alias))) providers.add(alias);
    }
    return providers;
  }

  public List<HCLBlock> getDefinedModules() {
    return getDefinedModules(null);
  }

  public List<HCLBlock> getDefinedModules(@Nullable String name) {
    return getDefinedHclBlocks(HCL_MODULE_IDENTIFIER, 1, name, null);
  }

  public List<HCLBlock> getDefinedOutputs() {
    return getDefinedHclBlocks(HCL_OUTPUT_IDENTIFIER, 1, null, null);
  }

  // Returns all 'terraform.required_version' defined in module.
  public List<String> getTerraformRequiredVersion() {
    List<String> found = new ArrayList<>();
    process(file -> {
      file.acceptChildren(new HCLElementVisitor() {
        @Override
        public void visitBlock(HCLBlock o) {
          if (!TfPsiPatterns.TerraformRootBlock.accepts(o)) return;
          HCLObject object = o.getObject();
          HCLProperty property = object != null ? object.findProperty(TfTypeModel.TerraformRequiredVersion.getName()) : null;
          HCLExpression value = property != null ? property.getValue() : null;
          if (value == null) return;
          if (value instanceof LiteralExpression literal) {
            found.add(literal.getUnquotedText());
          }
        }
      });
      return true;
    });
    return found;
  }

  public boolean isHCL2Supported() {
    Boolean value = LanguageCachedValueUtil.getCachedValue(this.moduleRoot, new IsHCL2SupportedCachedValueProvider(this));
    return value != null && value;
  }

  public TfTypeModel getModel() {
    return TypeModelProvider.getGlobalModel();
  }

  @Override
  public boolean equals(@Nullable Object other) {
    if (!(other instanceof Module otherModule)) return false;
    VirtualFile file = moduleRoot.getVirtualFile();
    return file != null ? file.equals(otherModule.moduleRoot.getVirtualFile()) : moduleRoot.equals(otherModule.moduleRoot);
  }

  @Override
  public int hashCode() {
    VirtualFile file = moduleRoot.getVirtualFile();
    return file != null ? file.hashCode() : moduleRoot.hashCode();
  }

  public HclType getType() {
    Map<String, @Nullable HclType> result = new HashMap<>();

    List<HCLBlock> outputs = getDefinedOutputs();
    for (HCLBlock output : outputs) {
      HCLObject object = output.getObject();
      HCLProperty property = object != null ? object.findProperty("value") : null;
      HCLExpression value = property != null ? property.getValue() : null;
      result.put(output.getName(), ExtensionsKt.getType(value));
    }

    // TODO: Should variables be in type?
    List<Variable> variables = getAllVariables();
    for (Variable variable : variables) {
      result.put(variable.getName(), variable.getCombinedType());
    }

    return HclTypeModelKt.ObjectType(result);
  }
}
