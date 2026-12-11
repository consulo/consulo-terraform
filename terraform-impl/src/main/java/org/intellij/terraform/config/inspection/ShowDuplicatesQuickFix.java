// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.inspection;

import consulo.application.ReadAction;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.psi.PsiElement;
import consulo.language.psi.SmartPointerManager;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.localize.LocalizeValue;
import consulo.navigation.ItemPresentation;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.usage.PsiElementUsageTarget;
import consulo.usage.PsiElementUsageTargetFactory;
import consulo.usage.UsageInfo;
import consulo.usage.UsageInfo2UsageAdapter;
import consulo.usage.UsageSearcher;
import consulo.usage.UsageTarget;
import consulo.usage.UsageViewManager;
import consulo.usage.UsageViewPresentation;
import org.intellij.terraform.config.model.ExtensionsKt;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

public class ShowDuplicatesQuickFix implements LocalQuickFix {
  private final SmartPsiElementPointer<PsiElement> psiPointer;
  private final List<SmartPsiElementPointer<PsiElement>> duplicatePointers;

  public ShowDuplicatesQuickFix(PsiElement psiElement, Collection<? extends PsiElement> duplicates) {
    psiPointer = SmartPointerManager.createPointer(psiElement);
    duplicatePointers = new ArrayList<>(duplicates.size());
    for (PsiElement duplicate : duplicates) {
      duplicatePointers.add(SmartPointerManager.createPointer(duplicate));
    }
  }

  @Override
  public boolean startInWriteAction() {
    return false;
  }

  @Override
  public LocalizeValue getName() {
    return HCLLocalize.showAllDuplicatesQuickFixName();
  }

  @Override
  public void applyFix(Project project, ProblemDescriptor descriptor) {
    PsiElement element = psiPointer.getElement();
    if (element == null) return;

    PsiElementUsageTarget target = PsiElementUsageTargetFactory.getInstance().create(element);
    ItemPresentation targetPresentation = target.getPresentation();
    String presentableText = targetPresentation != null ? targetPresentation.getPresentableText().get() : String.valueOf(element.getText());
    UsageViewPresentation presentation = new UsageViewPresentation();
    LocalizeValue title = HCLLocalize.showDuplicatesUsageViewTitle(presentableText);
    presentation.setTabName(title);
    presentation.setTabText(title);
    presentation.setScopeText(ExtensionsKt.getTerraformSearchScope(Objects.requireNonNull(descriptor.getPsiElement())).getDisplayName());

    List<UsageInfo> usageInfos = ReadAction.compute(() -> {
      List<UsageInfo> result = new ArrayList<>();
      for (SmartPsiElementPointer<PsiElement> pointer : duplicatePointers) {
        PsiElement duplicate = pointer.getElement();
        if (duplicate != null) {
          result.add(new UsageInfo(duplicate));
        }
      }
      return result;
    });
    if (usageInfos.isEmpty()) return;

    UsageViewManager.getInstance(project).searchAndShowUsages(new UsageTarget[]{target}, () -> (UsageSearcher)processor -> {
      for (UsageInfo usageInfo : usageInfos) {
        processor.test(new UsageInfo2UsageAdapter(usageInfo));
      }
    }, false, false, presentation, null);
  }
}
