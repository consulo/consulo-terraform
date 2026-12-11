// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.inspection;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import consulo.application.progress.ProgressIndicatorProvider;
import consulo.application.progress.ProgressManager;
import consulo.document.util.TextRange;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.LocalQuickFixProvider;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.psi.EmptyResolveMessageProvider;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiReference;
import consulo.language.psi.path.FileReferenceOwner;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.logging.Logger;
import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.actions.TfInitActionKt;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.common.Identifier;
import org.intellij.terraform.hcl.psi.common.SelectExpression;
import org.intellij.terraform.hil.HILLanguage;
import org.intellij.terraform.hil.codeinsight.HILVariableAnnotatorKt;
import org.intellij.terraform.hil.psi.ILSelectFromSomethingReferenceProviderKt;
import org.intellij.terraform.hil.psi.impl.ILExpressionBaseKt;
import org.intellij.terraform.opentofu.patterns.OpenTofuPatterns;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

@ExtensionImpl
public class HILUnresolvedReferenceInspection extends LocalInspectionTool implements DumbAware {
  private static final Logger LOG = Logger.getInstance(HILUnresolvedReferenceInspection.class);

  private final Set<Language> allowedLanguages = Set.of(HCLLanguage.INSTANCE, HILLanguage.INSTANCE);

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return (allowedLanguages.contains(file.getLanguage()) || UtilKt.isTfOrTofuPsiFile(file)) &&
           UtilKt.isTfOrTofuPsiFile(InjectedLanguageManager.getInstance(file.getProject()).getTopLevelFile(file));
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    return new MyEV(holder);
  }

  // registered for all languages
  @Override
  public @Nullable Language getLanguage() {
    return null;
  }

  @Override
  public String getShortName() {
    return "HILUnresolvedReference";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.hilUnresolvedReferenceInspectionDisplayName();
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HCLLocalize.terraformFilesInspectionGroupDisplayName();
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.ERROR;
  }

  public class MyEV extends PsiElementVisitor {
    private final ProblemsHolder holder;

    public MyEV(ProblemsHolder holder) {
      this.holder = holder;
    }

    public ProblemsHolder getHolder() {
      return holder;
    }

    @Override
    public void visitElement(PsiElement element) {
      for (HCLBlock block : PsiTreeUtil.collectParents(element, HCLBlock.class, true, it -> false)) {
        if (OpenTofuPatterns.EncryptionBlock.accepts(block)) return;
      }
      if (element instanceof Identifier identifier) {
        visitIdentifier(identifier);
        return;
      }
      ProgressIndicatorProvider.checkCanceled();
    }

    private void visitIdentifier(Identifier element) {
      ProgressIndicatorProvider.checkCanceled();
      if (ILExpressionBaseKt.getHCLHost(element) == null) return;

      if (!(element.getParent() instanceof SelectExpression<?> parent)) return;
      if (isFromPropertyInMovedBlock(parent)) {
        return;
      }
      if (parent.getFrom() == element) {
        checkReferences(element);
      }
      else if (HILVariableAnnotatorKt.isScopeElementReference(element, parent)) {
        // TODO: Check scope parameter reference
        checkReferences(element);
      }
      else if (HILVariableAnnotatorKt.isResourceInstanceReference(element, parent)) {
        // TODO: Check and report "no such resource of type" error
        checkReferences(element);
      }
      else if (HILVariableAnnotatorKt.isResourcePropertyReference(element, parent)) {
        // TODO: Check and report "no such resource property" error (only if there such resource)
        checkReferences(element);
      }
    }

    private void checkReferences(PsiElement value) {
      doCheckRefs(value, HCLPsiUtil.getReferencesSelectAware(value));
    }

    private void doCheckRefs(PsiElement value, PsiReference[] references) {
      for (PsiReference reference : references) {
        ProgressManager.checkCanceled();
        // In case of 'a.*.b' '*' bypasses references from 'a'
        if (reference.getElement() != value || isUrlReference(reference) || !hasBadResolve(reference, false)) {
          continue;
        }
        TextRange referenceRange = reference.getRangeInElement();

        LocalizeValue description = getErrorDescription(reference);
        if (referenceRange.getStartOffset() > referenceRange.getEndOffset()) {
          LOG.error("Reference range start offset > end offset:  " + reference +
                    ", start offset: " + referenceRange.getStartOffset() + ", end offset: " + referenceRange.getEndOffset());
        }
        List<LocalQuickFix> fixes = new ArrayList<>();
        if (reference instanceof LocalQuickFixProvider quickFixProvider) {
          @Nullable LocalQuickFix[] quickFixes = quickFixProvider.getQuickFixes();
          for (LocalQuickFix fix : quickFixes) if (fix != null) fixes.add(fix);
        }
        LocalQuickFix notInitialized = TfInitActionKt.createQuickFixNotInitialized(reference.getElement());
        if (notInitialized != null) fixes.add(notInitialized);
        holder.newProblem(description)
          .range(value, referenceRange)
          .highlightType(ProblemHighlightType.LIKE_UNKNOWN_SYMBOL)
          .withFixes(fixes)
          .create();
      }
    }
  }

  private boolean isFromPropertyInMovedBlock(SelectExpression<?> expression) {
    HCLProperty property = PsiTreeUtil.getParentOfType(expression, HCLProperty.class);
    if (property == null) return false;
    return TfPsiPatterns.FromPropertyInMovedBlock.accepts(property);
  }

  public boolean isUrlReference(PsiReference reference) {
    return reference instanceof FileReferenceOwner; // || reference is an XML AnchorReference
  }

  public LocalizeValue getErrorDescription(PsiReference reference) {
    if (reference instanceof EmptyResolveMessageProvider provider) {
      // the provider formats the message with the reference text
      return provider.buildUnresolvedMessage(reference.getCanonicalText());
    }
    else {
      return HCLLocalize.hilUnresolvedReferenceInspectionUnresolvedReferenceErrorMessage(reference.getCanonicalText());
    }
  }

  public boolean hasBadResolve(PsiReference reference, boolean checkSoft) {
    if (!checkSoft && reference.isSoft()) return false;
    return ILSelectFromSomethingReferenceProviderKt.resolve(reference, false, true).isEmpty();
  }
}
