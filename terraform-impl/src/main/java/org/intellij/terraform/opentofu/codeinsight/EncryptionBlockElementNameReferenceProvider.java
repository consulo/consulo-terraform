// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu.codeinsight;

import consulo.application.util.CachedValueProvider;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiModificationTracker;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.psi.util.LanguageCachedValueUtil;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.ProcessingContext;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLExpression;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hil.psi.HCLElementLazyReferenceBase;
import org.intellij.terraform.opentofu.OpenTofuFileType;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class EncryptionBlockElementNameReferenceProvider extends PsiReferenceProvider {
  public static final EncryptionBlockElementNameReferenceProvider INSTANCE = new EncryptionBlockElementNameReferenceProvider();

  private EncryptionBlockElementNameReferenceProvider() {
  }

  @Override
  public PsiReference[] getReferencesByElement(PsiElement element, ProcessingContext context) {
    if (Objects.requireNonNull(element.getContainingFile()).getFileType() != OpenTofuFileType.INSTANCE) return PsiReference.EMPTY_ARRAY;

    return new PsiReference[]{new HCLElementLazyReferenceBase<>(element, false) {
      @Override
      public List<PsiElement> resolve(boolean incompleteCode, boolean includeFake) {
        HCLProperty property = PsiTreeUtil.getParentOfType(element, HCLProperty.class, true);
        if (property == null) return List.of();
        List<HCLBlock> blocks = LanguageCachedValueUtil.getCachedValue(property, () -> {
          HCLExpression value = property.getValue();
          List<HCLBlock> result = OpenTofuReferenceContributorKt.findEncryptionElementByFQN(value != null ? value.getText() : null, property);
          return CachedValueProvider.Result.create(result, PsiModificationTracker.MODIFICATION_COUNT);
        });
        return new ArrayList<>(blocks);
      }
    }};
  }
}
