// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.codeinsight;

import consulo.language.editor.completion.CompletionContributor;
import consulo.language.editor.completion.CompletionParameters;
import consulo.language.editor.completion.CompletionProvider;
import consulo.language.editor.completion.CompletionResultSet;
import consulo.language.editor.completion.CompletionSorter;
import consulo.language.editor.completion.CompletionType;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementBuilder;
import consulo.language.editor.completion.lookup.LookupElementWeigher;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.pattern.PsiElementPattern;
import consulo.language.pattern.PsiFilePattern;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiLanguageInjectionHost;
import consulo.language.psi.PsiWhiteSpace;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.codeinsight.QuoteInsertHandler;
import org.intellij.terraform.config.codeinsight.TfCompletionUtil;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.documentation.psi.HclFakeElementPsiFactory;
import org.intellij.terraform.config.model.BaseModelType;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.NestingInfo;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.SimpleValueHint;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.patterns.HCLPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLFile;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.HCLValue;
import org.intellij.terraform.hil.HILFileType;
import org.intellij.terraform.hil.psi.ILExpression;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static consulo.language.pattern.PlatformPatterns.psiElement;

public final class HclBlockPropertiesCompletionProvider implements CompletionProvider {
  public static final HclBlockPropertiesCompletionProvider INSTANCE = new HclBlockPropertiesCompletionProvider();

  private static final CompletionSorter HclPropertiesSorter = CompletionSorter.emptySorter().weigh(new LookupElementWeigher("hcl.property.weigher") {
    @Override
    public Comparable weigh(LookupElement element) {
      if (!(element.getObject() instanceof PropertyOrBlockType propertyOrBlock)) return 10;
      return propertyOrBlock.getRequired() ? 0 : 1;
    }
  });

  private HclBlockPropertiesCompletionProvider() {
  }

  @Override
  public void addCompletions(CompletionParameters parameters, ProcessingContext context, CompletionResultSet result) {
    PsiElement position = parameters.getPosition();

    PsiElement original = parameters.getOriginalPosition();
    if (original == null) return;
    if (isInvalidCurly(original)) return;

    List<LookupElement> defaults = checkPropertyDefaults(position);
    // NOTE: do NOT check `defaults.isNotEmpty()` here.
    // We distinguish between:
    //  - `null` => this provider is NOT applicable to the current context, continue with `resolvePositionContext`
    //  - empty list => this provider IS applicable but has no suggestions (we must stop completion here
    //                  to avoid falling back to unrelated suggestions).
    // Returning an empty list signals "handled, but nothing to suggest" and prevents undesired fallthrough
    // Regression example: without this, `resource "aws_instance" "test" { ami = "<caret>"}` other resource's properties were suggested.
    if (defaults != null) {
      result.addAllElements(defaults);
      return;
    }

    HclPositionContext positionContext = resolvePositionContext(position);
    suggestCompletionsForContext(parameters, result, positionContext);
  }

  private static boolean isInvalidCurly(PsiElement original) {
    PsiElement parent = original.getParent();
    return original.getNode().getElementType() == HCLElementTypes.L_CURLY
           && parent instanceof HCLObject
           && parent.getParent() instanceof HCLBlock;
  }

  private static @Nullable List<LookupElement> checkPropertyDefaults(PsiElement position) {
    PsiElement parent = position.getParent();
    if (!(parent instanceof HCLIdentifier) && !(parent instanceof HCLStringLiteral)) return null;

    if (!(parent.getParent() instanceof HCLProperty container)) return null;
    if (!(container.getValue() instanceof HCLValue value)) return null;
    if (value != parent) return null;

    HCLBlock hclBlock = PsiTreeUtil.getParentOfType(container, HCLBlock.class, true);
    if (hclBlock == null) return null;
    if (!(TfModelHelper.getBlockProperties(hclBlock).get(container.getName()) instanceof PropertyType property)) return null;
    List<LookupElement> result = new ArrayList<>();
    for (String it : property.getType().getSuggestedValues()) {
      result.add(LookupElementBuilder.create(it));
    }

    if (property.getHint() instanceof SimpleValueHint hintOfProperty) {
      for (String it : hintOfProperty.getHint()) {
        result.add(LookupElementBuilder.create(it).withInsertHandler(QuoteInsertHandler.INSTANCE));
      }
    }

    return result;
  }

  private static HclPositionContext resolvePositionContext(PsiElement position) {
    PsiElement initialParent = position.getParent();

    if (initialParent instanceof HCLIdentifier || initialParent instanceof HCLStringLiteral) {
      PsiElement pob = initialParent.getParent();
      if (pob instanceof HCLProperty property) {
        HclType type = getRightTypeOfProperty(property);
        return new HclPositionContext(property.getParent(), false, true, type);
      }
      else if (pob instanceof HCLBlock block) {
        HCLElement[] nameElements = block.getNameElements();
        boolean isNameElement = nameElements.length > 0 && nameElements[0] == initialParent;
        PsiElement nextSibling = initialParent.getNextSibling();
        boolean followedByNewline = nextSibling instanceof PsiWhiteSpace && nextSibling.getText().contains("\n");
        boolean computedIsBlock = !(isNameElement && followedByNewline);

        return new HclPositionContext(block.getParent(), computedIsBlock, false, null);
      }
      else {
        return new HclPositionContext(initialParent, false, false, null);
      }
    }
    else {
      return new HclPositionContext(initialParent, false, false, null);
    }
  }

  private static @Nullable HclType getRightTypeOfProperty(HCLProperty pob) {
    if (!(pob.getValue() instanceof HCLValue value)) return null;
    HclType[] right = new HclType[]{ExtensionsKt.getType(value)};

    if (Objects.equals(right[0], Types.String) && value instanceof PsiLanguageInjectionHost) {
      InjectedLanguageManager.getInstance(pob.getProject()).enumerate(value, (injectedPsi, places) -> {
        if (injectedPsi.getFileType() == HILFileType.INSTANCE) {
          right[0] = Types.StringWithInjection;
          PsiElement root = injectedPsi.getFirstChild();
          if (root == injectedPsi.getLastChild() && root instanceof ILExpression ilExpression) {
            HclType type = ExtensionsKt.getType(ilExpression);
            if (type != null && !Objects.equals(type, Types.Any)) {
              right[0] = type;
            }
          }
        }
      });
    }
    return right[0];
  }

  private static void suggestCompletionsForContext(CompletionParameters parameters, CompletionResultSet result, HclPositionContext context) {
    if (!(context.getParent() instanceof HCLObject hclObject)) return;
    HCLObject parent = TfCompletionUtil.getOriginalObject(parameters, hclObject);
    if (!(parent.getParent() instanceof HCLBlock block)) return;
    Map<String, PropertyOrBlockType> properties = TfModelHelper.getBlockProperties(block);

    if (properties.isEmpty()) return;

    HclFakeElementPsiFactory fakeFactory = parent.getProject().getInstance(HclFakeElementPsiFactory.class);
    List<LookupElement> candidates = new ArrayList<>();
    for (PropertyOrBlockType it : properties.values()) {
      if (Constants.HAS_DYNAMIC_ATTRIBUTES.equals(it.getName()) || !it.getConfigurable()) continue;
      if (!isApplicableInContext(context, it)) continue;
      if (!shouldSuggestCandidate(parent, it)) continue;
      candidates.add(toLookupElement(it, parent, fakeFactory));
    }

    result.withRelevanceSorter(HclPropertiesSorter).addAllElements(candidates);
  }

  private static boolean isApplicableInContext(HclPositionContext context, PropertyOrBlockType candidate) {
    if (context.isProperty()) return isCompatiblePropertyType(candidate, context.getRightType());
    if (context.isBlock()) return candidate instanceof BlockType;
    return true;
  }

  private static boolean isCompatiblePropertyType(PropertyOrBlockType element, @Nullable HclType rightType) {
    return element instanceof PropertyType propertyType &&
           (Objects.equals(rightType, Types.StringWithInjection) || Objects.equals(propertyType.getType(), rightType));
  }

  private static boolean shouldSuggestCandidate(HCLObject parent, PropertyOrBlockType candidate) {
    if (candidate instanceof PropertyType) {
      return parent.findProperty(candidate.getName()) == null;
    }
    if (candidate instanceof BlockType blockType) {
      // If a block has max_items == 1, it is treated as a singleton block in Terraform schema.
      // In that case we only suggest it if it does not already exist in the parent
      NestingInfo nesting = blockType.getNesting();
      if (nesting != null && Objects.equals(nesting.getMax(), 1)) {
        for (HCLBlock it : parent.getBlockList()) {
          if (it.getName().equals(candidate.getName())) return false;
        }
        return true;
      }
      return true;
    }
    return false;
  }

  private static LookupElement toLookupElement(PropertyOrBlockType property, HCLObject parent, HclFakeElementPsiFactory fakeFactory) {
    if (property instanceof BaseModelType baseModelType && baseModelType.getDescriptionKind() != null) {
      HCLBlock block = PsiTreeUtil.getParentOfType(parent, HCLBlock.class, true);
      HCLProperty fakeProperty = block != null ? fakeFactory.createFakeHclProperty(block, property) : null;
      return TfCompletionUtil.createPropertyOrBlockType(property, property.getName(), fakeProperty);
    }
    else {
      return TfCompletionUtil.createPropertyOrBlockType(property, property.getName(), fakeFactory.getEmptyHclBlock());
    }
  }

  // Psi Patterns
  private static PsiElementPattern.Capture<PsiElement> getBlockPropertyKeyPattern(PsiFilePattern.Capture<HCLFile> filePattern) {
    return psiElement()
      .withElementType(HCLTokenTypes.IDENTIFYING_LITERALS)
      .inFile(filePattern)
      .withParent(HCLPatterns.Object)
      .withSuperParent(2, HCLPatterns.Block);
  }

  private static PsiElementPattern.Capture<PsiElement> getPropertyInBlockPattern(PsiFilePattern.Capture<HCLFile> filePattern) {
    return psiElement()
      .withElementType(HCLTokenTypes.IDENTIFYING_LITERALS)
      .inFile(filePattern)
      .withParent(HCLPatterns.IdentifierOrStringLiteral)
      .withSuperParent(2, HCLPatterns.Property)
      .withSuperParent(3, HCLPatterns.Object)
      .withSuperParent(4, HCLPatterns.Block);
  }

  private static PsiElementPattern.Capture<PsiElement> getNestedBlockPropertyPattern(PsiFilePattern.Capture<HCLFile> filePattern) {
    return psiElement()
      .withElementType(HCLTokenTypes.IDENTIFYING_LITERALS)
      .inFile(filePattern)
      .and(psiElement().insideStarting(HCLPatterns.Block))
      .withParent(HCLPatterns.IdentifierOrStringLiteral)
      .withSuperParent(2, HCLPatterns.Block)
      .withSuperParent(3, HCLPatterns.Object)
      .withSuperParent(4, HCLPatterns.Block);
  }

  public void registerTo(CompletionContributor contributor, PsiFilePattern.Capture<HCLFile> filePattern) {
    contributor.extend(CompletionType.BASIC, getBlockPropertyKeyPattern(filePattern), this);
    contributor.extend(CompletionType.BASIC, getPropertyInBlockPattern(filePattern), this);
    contributor.extend(CompletionType.BASIC, getNestedBlockPropertyPattern(filePattern), this);
  }

  private static final class HclPositionContext {
    private final @Nullable PsiElement parent;
    private final boolean isBlock;
    private final boolean isProperty;
    private final @Nullable HclType rightType;

    HclPositionContext(@Nullable PsiElement parent, boolean isBlock, boolean isProperty, @Nullable HclType rightType) {
      this.parent = parent;
      this.isBlock = isBlock;
      this.isProperty = isProperty;
      this.rightType = rightType;
    }

    @Nullable PsiElement getParent() {
      return parent;
    }

    boolean isBlock() {
      return isBlock;
    }

    boolean isProperty() {
      return isProperty;
    }

    @Nullable HclType getRightType() {
      return rightType;
    }
  }
}
