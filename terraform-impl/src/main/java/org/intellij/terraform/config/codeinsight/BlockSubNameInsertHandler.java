// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.codeinsight;

import consulo.codeEditor.Editor;
import consulo.language.codeStyle.CodeStyle;
import consulo.language.editor.completion.lookup.InsertHandler;
import consulo.language.editor.completion.lookup.InsertionContext;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.SmartPointerManager;
import consulo.project.Project;
import org.intellij.terraform.config.actions.ImportProviderService;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.HclTypeModelKt;
import org.intellij.terraform.config.model.ProviderTier;
import org.intellij.terraform.config.model.ProviderType;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.formatter.HclCodeStyleSettings;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.Objects;

public class BlockSubNameInsertHandler implements InsertHandler<LookupElement> {
  private final BlockType type;

  private final Set<ProviderTier> tiersNotToInsert = EnumSet.of(ProviderTier.TIER_LOCAL, ProviderTier.TIER_BUILTIN);

  public BlockSubNameInsertHandler(BlockType type) {
    this.type = type;
  }

  public BlockType getType() {
    return type;
  }

  public Set<ProviderTier> getTiersNotToInsert() {
    return tiersNotToInsert;
  }

  @Override
  public void handleInsert(InsertionContext context, LookupElement item) {
    Project project = context.getProject();
    if (project.isDisposed()) return;

    Editor editor = context.getEditor();
    PsiFile file = context.getFile();

    PsiElement element = file.findElementAt(context.getStartOffset());
    if (element == null) return;
    PsiElement parent;

    if (element instanceof HCLIdentifier) {
      parent = element.getParent();
      if (parent == null) return;
    }
    else if (element instanceof HCLStringLiteral) {
      parent = element.getParent();
      if (parent == null) return;
    }
    else if (element.getNode() != null && HCLTokenTypes.IDENTIFYING_LITERALS.contains(element.getNode().getElementType())) {
      element = Objects.requireNonNull(element.getParent());
      PsiElement p = element;
      if (p instanceof HCLElement) {
        parent = p instanceof HCLObject ? p : p.getParent();
        if (parent == null) return;
      }
      else {
        parent = p;
      }
    }
    else {
      return;
    }

    if (parent instanceof HCLProperty) {
      // ??? Do nothing
      return;
    }
    Integer offset = null;
    int already;
    int expected = type.getArgs();
    if (parent instanceof HCLBlock block && TfInsertHandlerService.isNextNameOnTheSameLine(element, context.getDocument())) {
      // Count existing arguments and add missing
      List<HCLElement> elements = Arrays.asList(block.getNameElements());
      already = elements.size() - 1;
      int i = elements.indexOf(element);
      assert i != -1;

      // Locate caret to next argument
      // Do not invoke completion for last name
      int lastIndex = elements.size() - 1;
      if (i < lastIndex && i + 1 != lastIndex) {
        HCLElement next = elements.get(i + 1);
        if (next.textContains('"') && next.getTextLength() < 3) {
          editor.getCaretModel().moveToOffset(next.getTextRange().getEndOffset() - 1);
          TfInsertHandlerService.scheduleBasicCompletion(context);
        }
      }
    }
    else {
      return;
    }

    if (already < expected) {
      offset = editor.getCaretModel().getOffset() + 2;
      TfInsertHandlerService.addArguments(expected - already, editor);
      if (expected - already != 1) { // Do not invoke completion for last name
        TfInsertHandlerService.scheduleBasicCompletion(context);
      }
    }

    HclCodeStyleSettings settings = CodeStyle.getCustomSettings(file, HclCodeStyleSettings.class);
    if (settings.IMPORT_PROVIDERS_AUTOMATICALLY) {
      ProviderType provider = HclTypeModelKt.getProviderForBlockType(type);
      if (provider != null && !tiersNotToInsert.contains(provider.getTier())
          && !TfTypeModel.collectProviderLocalNames(file).containsValue(provider.getFullName())) {
        ImportProviderService.getInstance(project).addSelectedProvider(provider, SmartPointerManager.createPointer(file));
      }
    }
    PsiDocumentManager.getInstance(project).commitDocument(editor.getDocument());

    if (offset != null) {
      editor.getCaretModel().moveToOffset(offset);
    }
    if (!type.getProperties().isEmpty()) {
      TfInsertHandlerService.getInstance(project).addBlockRequiredProperties(file, editor, project);
    }
  }
}
