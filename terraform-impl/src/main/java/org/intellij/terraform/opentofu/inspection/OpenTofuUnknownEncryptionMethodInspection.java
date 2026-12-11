// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu.inspection;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.LocalInspectionToolSession;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiReference;
import consulo.localize.LocalizeValue;
import consulo.terraform.localize.HCLLocalize;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElementVisitor;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.opentofu.OpenTofuConstants;
import org.intellij.terraform.opentofu.OpenTofuFileType;
import org.intellij.terraform.opentofu.patterns.OpenTofuPatterns;

@ExtensionImpl
public class OpenTofuUnknownEncryptionMethodInspection extends LocalInspectionTool {

  @Override
  public boolean isAvailableForFile(PsiFile file) {
    return file.getFileType() == OpenTofuFileType.INSTANCE;
  }

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly, LocalInspectionToolSession session, Object state) {
    return new EncryptionMethodPropertyVisitor(holder);
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "OpenTofuUnknownEncryptionMethod";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HCLLocalize.opentofuUnknownEncryptionMethodInspectionDisplayName();
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HCLLocalize.opentofuFilesInspectionGroupDisplayName();
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.ERROR;
  }

  public class EncryptionMethodPropertyVisitor extends HCLElementVisitor {
    private final ProblemsHolder holder;

    public EncryptionMethodPropertyVisitor(ProblemsHolder holder) {
      this.holder = holder;
    }

    public ProblemsHolder getHolder() {
      return holder;
    }

    @Override
    @RequiredReadAction
    public void visitIdentifier(HCLIdentifier identifier) {
      if (!OpenTofuPatterns.EncryptionMethodPropertyValue.accepts(identifier)) return;
      boolean resolved = false;
      for (PsiReference reference : identifier.getReferences()) {
        PsiElement target = reference.resolve();
        if (target instanceof HCLBlock block && OpenTofuConstants.TOFU_ENCRYPTION_METHOD_BLOCK.equals(UtilKt.getNameElementUnquoted(block, 0))) {
          resolved = true;
          break;
        }
      }
      if (!resolved) {
        holder.newProblem(HCLLocalize.opentofuUnknownEncryptionMethodInspectionMessage(StringUtil.notNullize(identifier.getName())))
          .range(identifier)
          .create();
      }
    }
  }
}
