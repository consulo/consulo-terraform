// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.codeinsight;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionProvider;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import consulo.logging.Logger;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.Hint;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.ReferenceHint;
import org.intellij.terraform.config.model.SimpleValueHint;
import org.intellij.terraform.config.model.Variable;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.codeinsight.HclBlockPropertiesCompletionProvider;
import org.intellij.terraform.hcl.codeinsight.HclBlockTypeNameCompletionProvider;
import org.intellij.terraform.hcl.codeinsight.HclKeywordsCompletionProvider;
import org.intellij.terraform.hcl.codeinsight.HclKeywordsCompletionProviderKt;
import org.intellij.terraform.hcl.codeinsight.HclRequiredProvidersCompletion;
import org.intellij.terraform.hcl.codeinsight.HclRootBlockCompletionProvider;
import org.intellij.terraform.hcl.patterns.HCLPatterns;
import org.intellij.terraform.hcl.psi.HCLArray;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.hil.codeinsight.HilCompletionContributor;
import org.intellij.terraform.hil.codeinsight.ReferenceCompletionHelper;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static consulo.language.pattern.PlatformPatterns.psiElement;

@ExtensionImpl
public class TfConfigCompletionContributor extends HilCompletionContributor {
  public static final Logger LOG = Logger.getInstance(TfConfigCompletionContributor.class);

  public TfConfigCompletionContributor() {
    extend(CompletionType.BASIC, HclKeywordsCompletionProviderKt.AfterCommaOrBracketPattern, HclKeywordsCompletionProvider.INSTANCE);

    HclRootBlockCompletionProvider.INSTANCE.registerTo(this, TfPsiPatterns.TerraformConfigFile);
    HclBlockPropertiesCompletionProvider.INSTANCE.registerTo(this, TfPsiPatterns.TerraformConfigFile);

    HclRequiredProvidersCompletion.INSTANCE.registerTo(this, TfPsiPatterns.TfRequiredProvidersBlock);

    // Block type or name
    HclBlockTypeNameCompletionProvider.INSTANCE.registerTo(this, TfPsiPatterns.TerraformConfigFile);

    //region InBlock Property value
    extend(null, psiElement().withElementType(HCLTokenTypes.IDENTIFYING_LITERALS)
      .inFile(TfPsiPatterns.TerraformConfigFile)
      .withParent(HCLPatterns.IdentifierOrStringLiteral)
      .withSuperParent(2, HCLPatterns.Property)
      .withSuperParent(3, HCLPatterns.Object)
      .withSuperParent(4, HCLPatterns.Block), PropertyValueCompletionProvider.INSTANCE);
    // depends_on completion
    extend(null, psiElement().withElementType(HCLTokenTypes.IDENTIFYING_LITERALS)
      .inFile(TfPsiPatterns.TerraformConfigFile)
      .withParent(HCLPatterns.IdentifierOrStringLiteral)
      .withSuperParent(2, HCLPatterns.Array)
      .withSuperParent(3, HCLPatterns.Property)
      .withSuperParent(4, HCLPatterns.Object)
      .withSuperParent(5, HCLPatterns.Block), PropertyValueCompletionProvider.INSTANCE);
    //endregion

    TfPropertyObjectKeyCompletionProvider.INSTANCE.registerTo(this, TfPsiPatterns.TerraformConfigFile);

    //region .tfvars
    // Variables in .tvars files
    extend(CompletionType.BASIC, psiElement().withElementType(HCLTokenTypes.IDENTIFYING_LITERALS)
      .inFile(TfPsiPatterns.TerraformVariablesFile)
      .andOr(
        psiElement()
          .withParent(HCLPatterns.File),
        psiElement()
          .withParent(HCLPatterns.IdentifierOrStringLiteral)
          .withSuperParent(2, HCLPatterns.Property)
          .withSuperParent(3, HCLPatterns.File)
      ), VariableNameTFVARSCompletionProvider.INSTANCE);
    extend(CompletionType.BASIC, psiElement().withElementType(HCLTokenTypes.IDENTIFYING_LITERALS)
      .inFile(TfPsiPatterns.TerraformVariablesFile)
      .andOr(
        psiElement()
          .withSuperParent(1, HCLPatterns.IdentifierOrStringLiteral)
          .withSuperParent(2, HCLPatterns.Property)
          .withSuperParent(3, HCLPatterns.Object)
          .withSuperParent(4, HCLPatterns.Property)
          .withSuperParent(5, HCLPatterns.File),
        psiElement()
          .withSuperParent(1, HCLPatterns.Object)
          .withSuperParent(2, HCLPatterns.Property)
          .withSuperParent(3, HCLPatterns.File)
      ), MappedVariableTFVARSCompletionProvider.INSTANCE);
    //endregion
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }

  public abstract static class TfCompletionProvider implements CompletionProvider {

    @RequiredReadAction
    protected boolean needCompletionForBlock(HCLBlock block, HCLProperty property, @Nullable String type) {
      boolean isRootBlock = TfPsiPatterns.RootBlock.accepts(block);

      // Since 'depends_on', 'provider' does not allow interpolations, don't add anything
      if (TfPsiPatterns.DependsOnPattern.accepts(property)) return true;
      if (property.getName().equals("provider") && (Objects.equals(type, "resource") || Objects.equals(type, "data")) && isRootBlock) {
        return true;
      }
      // Same for 'providers' binding in 'module'
      if (property.getName().equals("providers") && Objects.equals(type, "module") && isRootBlock) return true;

      Hint hint = TfModelHelper.getBlockProperties(block).get(property.getName()) instanceof PropertyType propertyType
                  ? propertyType.getHint()
                  : null;
      return hint instanceof SimpleValueHint || hint instanceof ReferenceHint;
    }
  }

  private static final class PropertyValueCompletionProvider extends TfCompletionProvider {
    static final PropertyValueCompletionProvider INSTANCE = new PropertyValueCompletionProvider();

    @Override
    @RequiredReadAction
    public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
      PsiElement position = parameters.getPosition();
      PsiElement parent = Objects.requireNonNull(position.getParent());
      boolean inArray = parent.getParent() instanceof HCLArray;
      if (LOG.isDebugEnabled()) {
        LOG.debug("TF.PropertyValueCompletionProvider{position=" + position + ", parent=" + parent + "}");
      }
      HCLProperty property = PsiTreeUtil.getParentOfType(position, HCLProperty.class);
      if (property == null) return;
      HCLBlock block = PsiTreeUtil.getParentOfType(property, HCLBlock.class);
      if (block == null) return;

      String type = UtilKt.getNameElementUnquoted(block, 0);
      // TODO: Replace with 'ReferenceHint'
      if (property.getName().equals(Constants.HCL_PROVIDER_IDENTIFIER)
          && (Objects.equals(type, Constants.HCL_RESOURCE_IDENTIFIER) || Objects.equals(type, Constants.HCL_DATASOURCE_IDENTIFIER))) {
        List<String> providers = ExtensionsKt.getTerraformModule(property).getProviderReferenceNames();
        List<LookupElement> lookups = new ArrayList<>();
        for (String it : providers) {
          lookups.add(LookupElementBuilder.create(it).withInsertHandler(QuoteInsertHandler.INSTANCE));
        }
        result.addAllElements(lookups);
        return;
      }
      if (TfPsiPatterns.DependsOnPattern.accepts(property) && inArray) {
        Module module = ExtensionsKt.getTerraformModule(property);
        List<String> all = new ArrayList<>();
        for (HCLBlock it : module.getDefinedResources()) {
          all.add(UtilKt.getNameElementUnquoted(it, 1) + "." + it.getName());
        }
        for (HCLBlock it : module.getDefinedDataSources()) {
          all.add("data." + UtilKt.getNameElementUnquoted(it, 1) + "." + it.getName());
        }
        for (HCLBlock it : module.getDefinedModules()) {
          all.add("module." + it.getName());
        }
        for (Variable it : module.getAllVariables()) {
          all.add("var." + it.getName());
        }

        String current;
        if (Objects.equals(type, Constants.HCL_DATASOURCE_IDENTIFIER)) {
          current = "data." + UtilKt.getNameElementUnquoted(block, 1) + "." + block.getName();
        }
        else if (Objects.equals(type, Constants.HCL_RESOURCE_IDENTIFIER)) {
          current = UtilKt.getNameElementUnquoted(block, 1) + "." + block.getName();
        }
        else if (Objects.equals(type, Constants.HCL_MODULE_IDENTIFIER)) {
          current = "module." + block.getName();
        }
        else if (Objects.equals(type, Constants.HCL_VARIABLE_IDENTIFIER)) {
          current = "var." + block.getName();
        }
        else {
          current = "unsupported";
        }

        List<LookupElement> lookups = new ArrayList<>();
        for (String it : all) {
          if (it.equals(current)) continue;
          lookups.add(LookupElementBuilder.create(it).withInsertHandler(QuoteInsertHandler.INSTANCE));
        }
        result.addAllElements(lookups);
        return;
      }
      if (!(TfModelHelper.getBlockProperties(block).get(property.getName()) instanceof PropertyType prop)) return;
      Hint hint = prop.getHint();
      if (hint == null) return;
      if (hint instanceof ReferenceHint referenceHint) {
        Module module = ExtensionsKt.getTerraformModule(property);
        for (String fqn : referenceHint.getHint()) {
          List<Object> found = ReferenceCompletionHelper.findByFQNRef(fqn, module);
          if (found == null) continue;
          for (Object it : found) {
            if (it instanceof String s) {
              result.addElement(LookupElementBuilder.create("${" + s + "}").withInsertHandler(QuoteInsertHandler.INSTANCE));
            }
          }
        }
        return;
      }
      // TODO: Support other hint types
    }
  }

  private static final class VariableNameTFVARSCompletionProvider extends TfCompletionProvider {
    static final VariableNameTFVARSCompletionProvider INSTANCE = new VariableNameTFVARSCompletionProvider();

    @Override
    @RequiredReadAction
    public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
      PsiElement position = parameters.getPosition();
      PsiElement parent = position.getParent();
      if (LOG.isDebugEnabled()) {
        LOG.debug("TF.VariableNameTFVARSCompletionProvider{position=" + position + ", parent=" + parent + "}");
      }
      Module module;
      if (parent instanceof HCLFile hclFile) {
        module = ExtensionsKt.getTerraformModule(hclFile);
      }
      else if (parent instanceof HCLElement hclElement) {
        if (!(hclElement.getParent() instanceof HCLProperty pp)) return;
        if (hclElement != pp.getNameIdentifier()) return;
        module = ExtensionsKt.getTerraformModule(hclElement);
      }
      else {
        return;
      }
      List<LookupElement> lookups = new ArrayList<>();
      for (Variable variable : module.getAllVariables()) {
        lookups.add(LookupElementBuilder.create(variable.getName()).withInsertHandler(ResourcePropertyInsertHandler.INSTANCE));
      }
      result.addAllElements(lookups);
    }
  }

  private static final class MappedVariableTFVARSCompletionProvider extends TfCompletionProvider {
    static final MappedVariableTFVARSCompletionProvider INSTANCE = new MappedVariableTFVARSCompletionProvider();

    @Override
    @RequiredReadAction
    public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
      PsiElement position = parameters.getPosition();
      PsiElement parent = position.getParent();
      if (LOG.isDebugEnabled()) {
        LOG.debug("TF.MappedVariableTFVARSCompletionProvider{position=" + position + ", parent=" + parent + "}");
      }
      HCLProperty varProperty;
      if (parent instanceof HCLObject) {
        PsiElement pp = parent.getParent();
        if (pp instanceof HCLProperty property) {
          varProperty = property;
        }
        else return;
      }
      else if (parent instanceof HCLElement) {
        if (!HCLPsiUtil.isPropertyKey(parent)) return;
        if (!(Objects.requireNonNull(parent.getParent()).getParent() instanceof HCLObject ppp)) return;
        if (!(ppp.getParent() instanceof HCLProperty pppp)) return;
        varProperty = pppp;
      }
      else return;

      if (!(varProperty.getParent() instanceof HCLFile)) return;

      List<Variable> variables = ExtensionsKt.getTerraformModule(varProperty).findVariables(varProperty.getName());
      List<LookupElement> lookups = new ArrayList<>();
      for (Variable variable : variables) {
        if (variable.getDefault() instanceof HCLObject defaultObject) {
          for (HCLProperty it : defaultObject.getPropertyList()) {
            lookups.add(LookupElementBuilder.create(it.getName()).withInsertHandler(ResourcePropertyInsertHandler.INSTANCE));
          }
        }
      }
      result.addAllElements(lookups);
    }
  }
}
